
/* Copyright (c) 2023-2026, RTE (http://www.rte-france.com)
* See AUTHORS.txt
* This Source Code Form is subject to the terms of the Mozilla Public
* License, v. 2.0. If a copy of the MPL was not distributed with this
* file, You can obtain one at http://mozilla.org/MPL/2.0/.
* SPDX-License-Identifier: MPL-2.0
* This file is part of the OperatorFabric project.
*/

package org.opfab.cards.publication.configuration;

import java.util.Optional;

import org.opfab.cards.publication.repositories.CardRepository;
import org.opfab.cards.publication.repositories.I18NRepository;
import org.opfab.cards.publication.repositories.I18NRepositoryImpl;
import org.opfab.cards.publication.repositories.ProcessRepositoryImpl;
import org.opfab.cards.publication.services.*;
import org.opfab.useractiontracing.services.UserActionLogService;
import org.opfab.utilities.eventbus.EventBus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;

@Service
public class Services {

    private final CardDeletionService cardDeletionService;

    private final CardProcessingService cardProcessingService;

    private final CardTranslationService cardTranslationService;

    private final CardReadAndAckService cardReadAndAckService;

    private final UserActionLogService userActionLogService;

    private final CardValidationService cardValidationService;

    private final CardPurgeService cardPurgeService;

    Services(
            UserActionLogService userActionLogService,
            CardRepository cardRepository,
            ExternalAppService externalAppService,
            Optional<I18NRepository> i18nRepository,
            EventBus eventBus,
            ObjectMapper objectMapper,
            @Value("${operatorfabric.cards-publication.checkAuthenticationForCardSending:true}") boolean checkAuthenticationForCardSending,
            @Value("${operatorfabric.cards-publication.checkPerimeterForCardSending:true}") boolean checkPerimeterForCardSending,
            @Value("${operatorfabric.cards-publication.checkEntityMembershipForCardSending:true}") boolean checkEntityMembershipForCardSending,
            @Value("${operatorfabric.cards-publication.authorizeToSendCardWithInvalidProcessState:false}") boolean authorizeToSendCardWithInvalidProcessState,
            @Value("${operatorfabric.cards-publication.cardSendingLimitCardCount:1000}") int cardSendingLimitCardCount,
            @Value("${operatorfabric.cards-publication.cardSendingLimitPeriod:3600}") int cardSendingLimitPeriod,
            @Value("${operatorfabric.cards-publication.activateCardSendingLimiter:true}") boolean activateCardSendingLimiter,
            @Value("${operatorfabric.servicesUrls.businessconfig:http://businessconfig:2100}") String businessconfigUrl,
            CustomScreenDataFields customScreenDataFields,
            CardPurgeService cardPurgeService) {

        if (!i18nRepository.isPresent()) {
            this.cardTranslationService = new CardTranslationService(
                    new I18NRepositoryImpl(eventBus, businessconfigUrl));
        } else {
            this.cardTranslationService = new CardTranslationService(i18nRepository.get());
        }
        this.userActionLogService = userActionLogService;
        CardNotificationService cardNotificationService = new CardNotificationService(eventBus, objectMapper,
                customScreenDataFields);
        cardValidationService = new CardValidationService(cardRepository,
                new ProcessRepositoryImpl(businessconfigUrl, eventBus));
        cardDeletionService = new CardDeletionService(cardNotificationService, cardRepository, externalAppService,
                checkAuthenticationForCardSending, checkPerimeterForCardSending, checkEntityMembershipForCardSending);
        cardProcessingService = new CardProcessingService(cardDeletionService, cardNotificationService,
                cardRepository, externalAppService,
                cardTranslationService, cardValidationService, checkAuthenticationForCardSending,
                checkPerimeterForCardSending, checkEntityMembershipForCardSending,
                authorizeToSendCardWithInvalidProcessState, cardSendingLimitCardCount, cardSendingLimitPeriod,
                activateCardSendingLimiter);
        cardReadAndAckService = new CardReadAndAckService(cardNotificationService, cardRepository);

        this.cardPurgeService = cardPurgeService;

    }

    public CardDeletionService getCardDeletionService() {
        return cardDeletionService;
    }

    public CardValidationService getCardValidationService() {
        return cardValidationService;
    }

    public CardProcessingService getCardProcessingService() {
        return cardProcessingService;
    }

    public CardReadAndAckService getCardReadAndAckService() {
        return cardReadAndAckService;
    }

    public CardTranslationService getCardTranslationService() {
        return cardTranslationService;
    }

    public UserActionLogService getUserActionLogService() {
        return userActionLogService;
    }

    public CardPurgeService getCardPurgeService() { return cardPurgeService; }

}
