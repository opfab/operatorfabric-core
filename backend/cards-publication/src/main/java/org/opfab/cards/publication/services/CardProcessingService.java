/* Copyright (c) 2018-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.cards.publication.services;

import org.opfab.cards.publication.model.*;
import org.opfab.cards.publication.ratelimiter.CardSendingLimiter;
import org.opfab.cards.publication.repositories.CardRepository;
import org.opfab.error.model.ApiError;
import org.opfab.error.model.ApiErrorException;
import org.opfab.common.users.CurrentUserWithPerimeters;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class CardProcessingService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CardProcessingService.class);

    private CardDeletionService cardDeletionService;
    private CardNotificationService cardNotificationService;
    private CardRepository cardRepository;
    private ExternalAppService externalAppService;
    private CardPermissionControlService cardPermissionControlService;
    private CardValidationService cardValidationService;
    private CardTranslationService cardTranslationService;
    private CardSendingLimiter cardSendingLimiter;

    // If true, OperatorFabric requires the connected account (user or application) to be authenticated
    // to send or delete a card via endpoint /cards.
    boolean checkAuthenticationForCardSending;
    // If true, OperatorFabric checks that the connected account has the right (via its perimeters) to
    // send a card with the given process/state via endpoint /cards.
    boolean checkPerimeterForCardSending;
    // If true, OperatorFabric checks that, when a card is sent with publisherType ENTITY via endpoint
    // /cards, the connected account (user or application) is actually a member of the entity used as
    // the card publisher. Disabling this check (setting it to false) allows an application account to
    // send a card on behalf of any entity, without being a member of it.
    boolean checkEntityMembershipForCardSending;
    boolean authorizeToSendCardWithInvalidProcessState;
    boolean activateCardSendingLimiter;

    public CardProcessingService(
            CardDeletionService cardDeletionService,
            CardNotificationService cardNotificationService,
            CardRepository cardRepository,
            ExternalAppService externalAppService,
            CardTranslationService cardTranslationService,
            CardValidationService cardValidationService,
            boolean checkAuthenticationForCardSending,
            boolean checkPerimeterForCardSending,
            boolean checkEntityMembershipForCardSending,
            boolean authorizeToSendCardWithInvalidProcessState,
            int cardSendingLimitCardCount,
            int cardSendingLimitPeriod,
            boolean activateCardSendingLimiter) {
        this.cardDeletionService = cardDeletionService;
        this.cardNotificationService = cardNotificationService;
        this.cardRepository = cardRepository;
        this.externalAppService = externalAppService;
        this.cardPermissionControlService = new CardPermissionControlService();
        this.cardValidationService = cardValidationService;
        this.cardSendingLimiter = new CardSendingLimiter(cardSendingLimitCardCount, cardSendingLimitPeriod);
        this.cardTranslationService = cardTranslationService;
        this.checkAuthenticationForCardSending = checkAuthenticationForCardSending;
        this.checkPerimeterForCardSending = checkPerimeterForCardSending;
        this.checkEntityMembershipForCardSending = checkEntityMembershipForCardSending;
        this.authorizeToSendCardWithInvalidProcessState = authorizeToSendCardWithInvalidProcessState;
        this.activateCardSendingLimiter = activateCardSendingLimiter;

    }

    // Entry point for cards sent by an external application via REST endpoint /cards or via Kafka.
    public void processCardFromExternalApplication(Card card) {
        processCardFromExternalApplication(card, Optional.empty(), Optional.empty(), false);
    }

    // Entry point for cards sent by an external application via REST endpoint /cards or via Kafka.
    public void processCardFromExternalApplication(Card card, Optional<CurrentUserWithPerimeters> user, Optional<Jwt> jwt,
            boolean dataFieldIncluded) {
        if (card.publisherType == null)
            card.publisherType = PublisherTypeEnum.EXTERNAL;

        if (user.isPresent() && checkAuthenticationForCardSending && !cardPermissionControlService
                .isCardPublisherAllowedForUser(card, user.get().getUserData().getLogin())) {

            throw new ApiErrorException(
                    new ApiError(HttpStatus.FORBIDDEN,
                            buildPublisherErrorMessage(card, user.get().getUserData().getLogin())));
        }
        this.cardValidationService.validate(card);
        if (!authorizeToSendCardWithInvalidProcessState)
            this.cardValidationService.checkProcessStateExistsInBundles(card);
        if (user.isPresent() && checkPerimeterForCardSending
                && !cardPermissionControlService.isUserAuthorizedToSendCard(card, user.get())) {
            throw new AccessDeniedException(String.format(
                    "user not authorized to send card with process %s and state %s as it is not permitted by his perimeters, the card is rejected",
                    card.process, card.state));
        }
        String cardSender = card.representative != null ? card.representative : card.publisher;
        if (activateCardSendingLimiter && !cardSendingLimiter.isNewSendingAllowed(cardSender))
            throw new ApiErrorException(
                    new ApiError(HttpStatus.TOO_MANY_REQUESTS,
                            String.format("Publisher %s has reached the card sending limit", card.publisher)));

        if (card.publisherType == PublisherTypeEnum.USER) {
            processOneCard(card, user, jwt, dataFieldIncluded);
        } else if (card.publisherType == PublisherTypeEnum.ENTITY && checkEntityMembershipForCardSending) {
            // keep the user so that processOneCard checks the connected account is actually
            // a member of the entity used as publisher
            processOneCard(card, user, jwt, dataFieldIncluded);
        } else {
            // set empty user otherwise it will be processed as a usercard
            //  and it will check entity membership
            processOneCard(card, Optional.empty(), jwt, dataFieldIncluded);
        }
    }

    public void patchCard(String id, Card cardPatch, Optional<CurrentUserWithPerimeters> user, Optional<Jwt> jwt) {
        Card cardToPatch = cardRepository.findCardById(id, true);

        if (cardToPatch == null) {
            throw new ApiErrorException(
                    new ApiError(HttpStatus.NOT_FOUND, String.format("Card with id %s not found", id)));
        }

        this.cardValidationService.validateCardForPatch(cardPatch, cardToPatch);

        this.processCardFromExternalApplication(cardToPatch.patch(cardPatch), user, jwt, true);
    }

    public void processUserCard(Card card, CurrentUserWithPerimeters user, Optional<Jwt> jwt) {
        if (card.publisherType != PublisherTypeEnum.USER) {
            card.publisherType = PublisherTypeEnum.ENTITY;
        }
        this.cardValidationService.validate(card);
        if (!authorizeToSendCardWithInvalidProcessState)
            this.cardValidationService.checkProcessStateExistsInBundles(card);
        processOneCard(card, Optional.of(user), jwt, false);
    }

    private void processOneCard(Card card, Optional<CurrentUserWithPerimeters> user, Optional<Jwt> jwt,
            boolean dataFieldIncluded) {
        card.prepare(Instant.ofEpochMilli(Instant.now().toEpochMilli()));
        cardTranslationService.translate(card);
        Card oldCard = getExistingCard(card.id, dataFieldIncluded);
        if (user.isPresent()) {
            if (oldCard != null && !cardPermissionControlService.isUserAllowedToEditCard(user.get(), card, oldCard))
                throw new ApiErrorException(
                        new ApiError(HttpStatus.FORBIDDEN,
                                "User is not the sender of the original card or user is not part of entities allowed to edit card. Card is rejected"));

            if (!cardPermissionControlService.isUserAuthorizedToSendCard(card, user.get())) {
                throw new AccessDeniedException(String.format(
                        "user not authorized to send card with process %s and state %s as it is not permitted by his perimeters, the card is rejected",
                        card.process, card.state));
            }

            if (!cardPermissionControlService.isCardPublisherInUserEntities(card, user.get()) &&
                    !cardPermissionControlService.isCardPublisherTheUserHimself(card, user.get()))
                // throw a runtime exception to be handled by Mono.onErrorResume()
                throw new IllegalArgumentException("Publisher is not valid, the card is rejected");
        }

        boolean storeOnlyInArchives = isCardToBeStoredOnlyInArchives(card);

        if (!storeOnlyInArchives) {
            if (oldCard != null) {
                processCardUpdate(card, oldCard);
                processChildCardsWhenCardUpdate(card, jwt);
            }
            externalAppService.sendCardToExternalApplication(card, jwt);
            enrichWithParentDates(card);

            cardRepository.saveCard(card);
            if (oldCard == null)
                cardNotificationService.notifyOneCard(card, CardOperationTypeEnum.ADD);
            else
                cardNotificationService.notifyOneCard(card, CardOperationTypeEnum.UPDATE);
        }
        if (storeOnlyInArchives && oldCard != null) {
            cardRepository.deleteCard(oldCard);
            if (shouldKeepPublishDate(card)) {
                card.publishDate = oldCard.publishDate;
            }
        }

        // IMPORTANT: The deletionDate of the old card must be set to the publishDate of
        // the new card.
        // This is a crucial step when consulting archived cards via the card
        // consultation service.
        // If a child card is set as deleted before its parent card, the user will not
        // see the child card when
        // the old parent card is displayed.
        cardRepository.setArchivedCardAsDeleted(card.process, card.processInstanceId, card.publishDate);
        cardRepository.saveCardToArchive(new ArchivedCard(card));

        log.debug("Card persisted (process = {} , processInstanceId= {} , state = {} ", card.process,
                card.processInstanceId, card.state);
    }

    private boolean isCardToBeStoredOnlyInArchives(Card card) {
        return (card.actions != null && card.actions.indexOf(CardActionEnum.STORE_ONLY_IN_ARCHIVES) >= 0);
    }

    private Card getExistingCard(String cardId, boolean dataFieldIncluded) {
        return cardRepository.findCardById(cardId, dataFieldIncluded);
    }

    private Void processChildCardsWhenCardUpdate(Card card, Optional<Jwt> jwt) {
        String idCard = card.process + "." + card.processInstanceId;
        Optional<List<Card>> childCards = cardRepository
                .findChildCard(cardRepository.findCardById(idCard, false));
        if (childCards.isPresent()) {
            if (!shouldKeepChildCards(card)) {
                deleteCards(childCards.get(), card.publishDate, jwt);
            } else {
                cardRepository.setChildCardDates(card.id, card.startDate,
                        getChildEndDateFromParent(card));
            }
        }
        return null;
    }

    private Instant getChildEndDateFromParent(Card parent) {
        if (parent.endDate != null) {
            return parent.endDate;
        } else {
            return parent.startDate.isAfter(parent.publishDate) ? parent.startDate
                    : parent.publishDate;
        }
    }

    private void processCardUpdate(Card card, Card oldCard) {
        if (shouldKeepAcksAndReads(card)) {
            card.usersAcks = oldCard.usersAcks;
            card.usersReads = oldCard.usersReads;
            card.entitiesAcks = oldCard.entitiesAcks;
        }
        if (shouldKeepPublishDate(card)) {
            card.publishDate = oldCard.publishDate;
        }
    }

    private void enrichWithParentDates(Card card) {
        if (card == null || card.parentCardId == null) {
            return;
        }

        Card parentCard = getExistingCard(card.parentCardId, false);

        if (parentCard == null) {
            log.warn(
                    "Parent card {} not found for child {}, processing without inherited dates",
                    card.parentCardId,
                    card.id);
            return;
        }

        card.startDate = parentCard.startDate;
        card.endDate = getChildEndDateFromParent(parentCard);
    }

    private boolean shouldKeepChildCards(Card card) {
        return card.actions != null && card.actions.indexOf(CardActionEnum.KEEP_CHILD_CARDS) >= 0;
    }

    private boolean shouldKeepPublishDate(Card card) {
        return card.actions != null && card.actions.indexOf(CardActionEnum.KEEP_EXISTING_PUBLISH_DATE) >= 0;
    }

    private boolean shouldKeepAcksAndReads(Card card) {
        return card.actions != null && card.actions.indexOf(CardActionEnum.KEEP_EXISTING_ACKS_AND_READS) >= 0;
    }

    private void deleteCards(List<Card> cardPublicationData, Instant deletionDate, Optional<Jwt> jwt) {
        cardPublicationData.forEach(x -> cardDeletionService.deleteCardInRepository(x.id, deletionDate, jwt));
    }

    private String buildPublisherErrorMessage(Card card, String login) {
        String errorMessagePrefix = "Card publisher is set to " + card.publisher + " and account login is "
                + login;
        if (card.representative != null) {
            errorMessagePrefix = "Card representative is set to " + card.representative + " and account login is "
                    + login;
        }
        return errorMessagePrefix + ", the card cannot be sent";
    }

    public void resetRateLimiter() {
        this.cardSendingLimiter.reset();
    }

}
