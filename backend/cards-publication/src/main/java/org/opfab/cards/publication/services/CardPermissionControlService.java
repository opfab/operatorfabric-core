/* Copyright (c) 2022-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */
package org.opfab.cards.publication.services;

import org.opfab.cards.publication.model.Card;
import org.opfab.cards.publication.model.PublisherTypeEnum;
import org.opfab.common.users.ComputedPerimeter;
import org.opfab.common.users.CurrentUserWithPerimeters;
import org.opfab.common.users.PermissionEnum;
import org.opfab.common.users.RightEnum;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class CardPermissionControlService {

    boolean isCardPublisherAllowedForUser(Card card, String login) {
        if (card.representative != null) {
            if (card.representativeType.equals(org.opfab.cards.publication.model.PublisherTypeEnum.EXTERNAL))
                return card.representative.equalsIgnoreCase(login);
        } else if (card.publisherType.equals(org.opfab.cards.publication.model.PublisherTypeEnum.EXTERNAL)) {
            return card.publisher.equalsIgnoreCase(login);
        }
        return true;
    }

    boolean isUserAllowedToEditCard(CurrentUserWithPerimeters user, Card card, Card oldCard) {
        return oldCard.publisher.equals(card.publisher) || isUserInEntityAllowedToEditCard(oldCard, user);
    }

    private boolean isUserInEntityAllowedToEditCard(Card card, CurrentUserWithPerimeters user) {
        if (user.getUserData().getEntities().contains(card.publisher))
            return true;
        List<String> entitiesAllowed = card.entitiesAllowedToEdit;
        if (entitiesAllowed != null) {
            List<String> userEntitiesAllowed = user.getUserData().getEntities().stream()
                    .filter(entitiesAllowed::contains).toList();
            return !userEntitiesAllowed.isEmpty();
        }
        return false;
    }

    boolean isCardPublisherInUserEntities(Card card, CurrentUserWithPerimeters user) {
        Optional<List<String>> entitiesUser = Optional.ofNullable(user.getUserData().getEntities());
        // Check that publisher is included in user entities
        return entitiesUser.isPresent() &&
                !entitiesUser.get().isEmpty() &&
                entitiesUser.get().contains(card.publisher) &&
                card.publisherType != PublisherTypeEnum.USER;
    }

    boolean isCardPublisherTheUserHimself(Card card, CurrentUserWithPerimeters user) {
        return card.publisherType == PublisherTypeEnum.USER && card.publisher.equals(user.getUserData().getLogin());
    }

    DeletionPermission isUserAllowedToDeleteThisCard(Card card, CurrentUserWithPerimeters user,
            boolean checkPerimeterForCardSending, boolean checkEntityMembershipForCardSending) {
        if (hasCurrentUserAnyPermission(user, PermissionEnum.ADMIN)) return DeletionPermission.ALLOWED;
        if (isCurrentUserReadOnly(user)) return DeletionPermission.READ_ONLY;

        if (card.representative != null) {
            if (card.representativeType == PublisherTypeEnum.EXTERNAL) {
                return card.representative.equalsIgnoreCase(user.getUserData().getLogin())
                        ? DeletionPermission.ALLOWED : DeletionPermission.LOGIN_MISMATCH;
            }
            if (card.representativeType == PublisherTypeEnum.ENTITY) {
                return checkEntityDeletionPermission(card.representative, card, user,
                        checkPerimeterForCardSending, checkEntityMembershipForCardSending);
            }
        }
        if (card.publisherType == PublisherTypeEnum.ENTITY) {
            return checkEntityDeletionPermission(card.publisher, card, user,
                    checkPerimeterForCardSending, checkEntityMembershipForCardSending);
        }
        return card.publisher.equalsIgnoreCase(user.getUserData().getLogin())
                ? DeletionPermission.ALLOWED : DeletionPermission.LOGIN_MISMATCH;
    }

    private DeletionPermission checkEntityDeletionPermission(String entity, Card card, CurrentUserWithPerimeters user,
            boolean checkPerimeterForCardSending, boolean checkEntityMembershipForCardSending) {
        if (checkEntityMembershipForCardSending && !user.getUserData().getEntities().contains(entity)) {
            return DeletionPermission.NOT_ENTITY_MEMBER;
        }
        if (checkPerimeterForCardSending && !checkUserPerimeterForCard(user.getComputedPerimeters(), card)) {
            return DeletionPermission.NO_WRITE_PERIMETER;
        }
        return DeletionPermission.ALLOWED;
    }

    /*
     * 1st check : not a READONLY user
     * 2nd check : card.publisherType == ENTITY
     * 3rd check : the card has been sent by an entity of the user connected
     * 4th check : the user has the Write access to the process/state of the card
     */
    boolean isUserAllowedToDeleteThisUserCard(Card card, CurrentUserWithPerimeters user) {
        return !isCurrentUserReadOnly(user)
                && card.publisherType == org.opfab.cards.publication.model.PublisherTypeEnum.ENTITY
                && user.getUserData().getEntities().contains(card.publisher)
                && checkUserPerimeterForCard(user.getComputedPerimeters(), card);
    }

    boolean isUserAuthorizedToSendCard(Card card, CurrentUserWithPerimeters user) {
        return !isCurrentUserReadOnly(user) && checkUserPerimeterForCard(user.getComputedPerimeters(), card);
    }

    boolean isCurrentUserReadOnly(CurrentUserWithPerimeters user) {
        return hasCurrentUserAnyPermission(user, PermissionEnum.READONLY);
    }

    boolean hasCurrentUserAnyPermission(CurrentUserWithPerimeters user, PermissionEnum... permissions) {
        if (permissions == null || user.getPermissions() == null)
            return false;
        List<PermissionEnum> permissionsList = Arrays.asList(permissions);
        return user.getPermissions().stream().filter(role -> permissionsList.indexOf(role) >= 0).count() > 0;
    }

    private boolean checkUserPerimeterForCard(List<ComputedPerimeter> perimeters, Card card) {
        Optional<ComputedPerimeter> cardPerimeter = perimeters.stream()
                .filter(x -> x.getState().equalsIgnoreCase(card.state) && x.getProcess().equalsIgnoreCase(card.process))
                .findFirst();
        return cardPerimeter.isPresent() && RightEnum.ReceiveAndWrite.equals(cardPerimeter.get().getRights());
    }
}
