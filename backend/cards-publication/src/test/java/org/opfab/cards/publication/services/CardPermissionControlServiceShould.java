/* Copyright (c) 2022-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.cards.publication.services;

import org.junit.jupiter.api.Test;
import org.opfab.cards.publication.model.*;
import org.opfab.common.users.ComputedPerimeter;
import org.opfab.common.users.CurrentUserWithPerimeters;
import org.opfab.common.users.RightEnum;
import org.opfab.common.users.User;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CardPermissionControlServiceShould {

    private CardPermissionControlService cardPermissionControlService;
    private User user;
    private CurrentUserWithPerimeters currentUserWithPerimeters;

    public CardPermissionControlServiceShould() {
        cardPermissionControlService = new CardPermissionControlService();

        user = new User();
        user.setLogin("dummyUser");
        user.setFirstName("Test");
        user.setLastName("User");
        List<String> groups = new ArrayList<>();
        groups.add("rte");
        groups.add("operator");
        user.setGroups(groups);
        List<String> entities = new ArrayList<>();
        entities.add("newPublisherId");
        entities.add("entity2");
        user.setEntities(entities);
        currentUserWithPerimeters = new CurrentUserWithPerimeters();
        currentUserWithPerimeters.setUserData(user);
        ComputedPerimeter c1 = new ComputedPerimeter();
        ComputedPerimeter c2 = new ComputedPerimeter();
        ComputedPerimeter c3 = new ComputedPerimeter();
        c1.setProcess("PROCESS_CARD_USER");
        c1.setState("STATE1");
        c1.setRights(RightEnum.ReceiveAndWrite);
        c2.setProcess("PROCESS_CARD_USER");
        c2.setState("STATE2");
        c2.setRights(RightEnum.Receive);
        c3.setProcess("PROCESS_CARD_USER");
        c3.setState("STATE3");
        c3.setRights(RightEnum.ReceiveAndWrite);
        List<ComputedPerimeter> list = new ArrayList<>();
        list.add(c1);
        list.add(c2);
        list.add(c3);
        currentUserWithPerimeters.setComputedPerimeters(list);
    }

    @Test
    void isUserAllowedToDeleteThisUserCard() {
        Card cardExternal1 = new Card();
        cardExternal1.publisher = "PUBLISHER_1";
        cardExternal1.processVersion = "O";
        cardExternal1.processInstanceId = "PROCESS_1";
        cardExternal1.severity = SeverityEnum.ALARM;
        cardExternal1.title = new I18n("title", null);
        cardExternal1.summary = new I18n("summary", null);
        cardExternal1.startDate = Instant.now();
        cardExternal1.timeSpans = Arrays.asList(new TimeSpan(Instant.ofEpochMilli(123l), null));
        cardExternal1.process = "process1";
        cardExternal1.state = "state1";

        Card cardExternal2 = new Card();
        cardExternal2.publisher = "entity2";
        cardExternal2.processVersion = "O";
        cardExternal2.processInstanceId = "PROCESS_1";
        cardExternal2.severity = SeverityEnum.ALARM;
        cardExternal2.title = new I18n("title", null);
        cardExternal2.summary = new I18n("summary", null);
        cardExternal2.startDate = Instant.now();
        cardExternal2.timeSpans = Arrays.asList(new TimeSpan(Instant.ofEpochMilli(123l), null));
        cardExternal2.process = "process1";
        cardExternal2.state = "state1";

        Card cardFromAnEntity1 = new Card();
        cardFromAnEntity1.publisher = "entity3";
        cardFromAnEntity1.publisherType = PublisherTypeEnum.ENTITY;
        cardFromAnEntity1.processVersion = "O";
        cardFromAnEntity1.processInstanceId = "PROCESS_1";
        cardFromAnEntity1.severity = SeverityEnum.ALARM;
        cardFromAnEntity1.title = new I18n("title", null);
        cardFromAnEntity1.summary = new I18n("summary", null);
        cardFromAnEntity1.startDate = Instant.now();
        cardFromAnEntity1.timeSpans = Arrays.asList(new TimeSpan(Instant.ofEpochMilli(123l), null));
        cardFromAnEntity1.process = "process1";
        cardFromAnEntity1.state = "state1";

        Card cardFromAnEntity2 = new Card();
        cardFromAnEntity2.publisher = "entity2";
        cardFromAnEntity2.publisherType = PublisherTypeEnum.ENTITY;
        cardFromAnEntity2.processVersion = "O";
        cardFromAnEntity2.processInstanceId = "PROCESS_1";
        cardFromAnEntity2.severity = SeverityEnum.ALARM;
        cardFromAnEntity2.title = new I18n("title", null);
        cardFromAnEntity2.summary = new I18n("summary", null);
        cardFromAnEntity2.startDate = Instant.now();
        cardFromAnEntity2.timeSpans = Arrays.asList(new TimeSpan(Instant.ofEpochMilli(123l), null));
        cardFromAnEntity2.process = "PROCESS_NOT_IN_PERIMETER";
        cardFromAnEntity2.state = "STATE_NOT_IN_PERIMETER";

        Card cardFromAnEntity3 = new Card();
        cardFromAnEntity3.publisher = "entity2";
        cardFromAnEntity3.publisherType = PublisherTypeEnum.ENTITY;
        cardFromAnEntity3.processVersion = "O";
        cardFromAnEntity3.processInstanceId = "PROCESS_1";
        cardFromAnEntity3.severity = SeverityEnum.ALARM;
        cardFromAnEntity3.title = new I18n("title", null);
        cardFromAnEntity3.summary = new I18n("summary", null);
        cardFromAnEntity3.startDate = Instant.now();
        cardFromAnEntity3.timeSpans = Arrays.asList(new TimeSpan(Instant.ofEpochMilli(123l), null));
        cardFromAnEntity3.process = "PROCESS_CARD_USER";
        cardFromAnEntity3.state = "STATE2";

        Card cardFromAnEntity4 = new Card();
        cardFromAnEntity4.publisher = "entity2";
        cardFromAnEntity4.publisherType = PublisherTypeEnum.ENTITY;
        cardFromAnEntity4.processVersion = "O";
        cardFromAnEntity4.processInstanceId = "PROCESS_1";
        cardFromAnEntity4.severity = SeverityEnum.ALARM;
        cardFromAnEntity4.title = new I18n("title", null);
        cardFromAnEntity4.summary = new I18n("summary", null);
        cardFromAnEntity4.startDate = Instant.now();
        cardFromAnEntity4.timeSpans = Arrays.asList(new TimeSpan(Instant.ofEpochMilli(123l), null));
        cardFromAnEntity4.process = "PROCESS_CARD_USER";
        cardFromAnEntity4.state = "STATE1";

        Card cardFromAnEntity5 = new Card();
        cardFromAnEntity5.publisher = "entity2";
        cardFromAnEntity5.publisherType = PublisherTypeEnum.ENTITY;
        cardFromAnEntity5.processVersion = "O";
        cardFromAnEntity5.processInstanceId = "PROCESS_1";
        cardFromAnEntity5.severity = SeverityEnum.ALARM;
        cardFromAnEntity5.title = new I18n("title", null);
        cardFromAnEntity5.summary = new I18n("summary", null);
        cardFromAnEntity5.startDate = Instant.now();
        cardFromAnEntity5.timeSpans = Arrays.asList(new TimeSpan(Instant.ofEpochMilli(123l), null));
        cardFromAnEntity5.process = "PROCESS_CARD_USER";
        cardFromAnEntity5.state = "STATE3";

        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisUserCard(cardExternal1, currentUserWithPerimeters))
                .isFalse();
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisUserCard(cardExternal2, currentUserWithPerimeters))
                .isFalse();
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisUserCard(cardFromAnEntity1,
                currentUserWithPerimeters)).isFalse();
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisUserCard(cardFromAnEntity2,
                currentUserWithPerimeters)).isFalse();
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisUserCard(cardFromAnEntity3,
                currentUserWithPerimeters)).isFalse();
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisUserCard(cardFromAnEntity4,
                currentUserWithPerimeters)).isTrue();
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisUserCard(cardFromAnEntity5,
                currentUserWithPerimeters)).isTrue();
    }

    @Test
    void isUserAllowedToDeleteThisCard() {
        Card cardFromUser = new Card();
        cardFromUser.publisher = "dummyUser";
        cardFromUser.publisherType = PublisherTypeEnum.USER;
        cardFromUser.process = "process1";
        cardFromUser.state = "state1";

        Card cardFromOtherUser = new Card();
        cardFromOtherUser.publisher = "otherUser";
        cardFromOtherUser.publisherType = PublisherTypeEnum.USER;
        cardFromOtherUser.process = "process1";
        cardFromOtherUser.state = "state1";

        Card cardWithRepresentative = new Card();
        cardWithRepresentative.publisher = "otherUser";
        cardWithRepresentative.publisherType = PublisherTypeEnum.USER;
        cardWithRepresentative.representative = "dummyUser";
        cardWithRepresentative.representativeType = PublisherTypeEnum.EXTERNAL;
        cardWithRepresentative.process = "process1";
        cardWithRepresentative.state = "state1";

        // card published by an entity the user does NOT belong to, but with an EXTERNAL representative
        // whose login matches the current user : the representative takes precedence over the publisher entity
        Card cardEntityPublisherWithMatchingExternalRepresentative = new Card();
        cardEntityPublisherWithMatchingExternalRepresentative.publisher = "entity3";
        cardEntityPublisherWithMatchingExternalRepresentative.publisherType = PublisherTypeEnum.ENTITY;
        cardEntityPublisherWithMatchingExternalRepresentative.representative = "dummyUser";
        cardEntityPublisherWithMatchingExternalRepresentative.representativeType = PublisherTypeEnum.EXTERNAL;
        cardEntityPublisherWithMatchingExternalRepresentative.process = "process1";
        cardEntityPublisherWithMatchingExternalRepresentative.state = "state1";

        // same as above, but the representative login does NOT match the current user
        Card cardEntityPublisherWithNonMatchingExternalRepresentative = new Card();
        cardEntityPublisherWithNonMatchingExternalRepresentative.publisher = "entity3";
        cardEntityPublisherWithNonMatchingExternalRepresentative.publisherType = PublisherTypeEnum.ENTITY;
        cardEntityPublisherWithNonMatchingExternalRepresentative.representative = "someOtherUser";
        cardEntityPublisherWithNonMatchingExternalRepresentative.representativeType = PublisherTypeEnum.EXTERNAL;
        cardEntityPublisherWithNonMatchingExternalRepresentative.process = "process1";
        cardEntityPublisherWithNonMatchingExternalRepresentative.state = "state1";

        // card with an ENTITY representative the user belongs to, with a perimeter giving ReceiveAndWrite rights
        Card cardWithEntityRepresentativeUserIsMemberOf = new Card();
        cardWithEntityRepresentativeUserIsMemberOf.publisher = "someExternalPublisher";
        cardWithEntityRepresentativeUserIsMemberOf.publisherType = PublisherTypeEnum.EXTERNAL;
        cardWithEntityRepresentativeUserIsMemberOf.representative = "entity2";
        cardWithEntityRepresentativeUserIsMemberOf.representativeType = PublisherTypeEnum.ENTITY;
        cardWithEntityRepresentativeUserIsMemberOf.process = "PROCESS_CARD_USER";
        cardWithEntityRepresentativeUserIsMemberOf.state = "STATE1";

        // card with an ENTITY representative the user does NOT belong to
        Card cardWithEntityRepresentativeUserIsNotMemberOf = new Card();
        cardWithEntityRepresentativeUserIsNotMemberOf.publisher = "someExternalPublisher";
        cardWithEntityRepresentativeUserIsNotMemberOf.publisherType = PublisherTypeEnum.EXTERNAL;
        cardWithEntityRepresentativeUserIsNotMemberOf.representative = "entity3";
        cardWithEntityRepresentativeUserIsNotMemberOf.representativeType = PublisherTypeEnum.ENTITY;
        cardWithEntityRepresentativeUserIsNotMemberOf.process = "PROCESS_CARD_USER";
        cardWithEntityRepresentativeUserIsNotMemberOf.state = "STATE1";

        // card published by an entity the user belongs to, with a perimeter giving ReceiveAndWrite rights
        Card cardMemberWithWritePerimeter = new Card();
        cardMemberWithWritePerimeter.publisher = "entity2";
        cardMemberWithWritePerimeter.publisherType = PublisherTypeEnum.ENTITY;
        cardMemberWithWritePerimeter.process = "PROCESS_CARD_USER";
        cardMemberWithWritePerimeter.state = "STATE1";

        // card published by an entity the user belongs to, but with a perimeter giving only Receive rights
        Card cardMemberWithReadOnlyPerimeter = new Card();
        cardMemberWithReadOnlyPerimeter.publisher = "entity2";
        cardMemberWithReadOnlyPerimeter.publisherType = PublisherTypeEnum.ENTITY;
        cardMemberWithReadOnlyPerimeter.process = "PROCESS_CARD_USER";
        cardMemberWithReadOnlyPerimeter.state = "STATE2";

        // card published by an entity the user does NOT belong to, process/state matching a ReceiveAndWrite perimeter
        Card cardNonMemberWithWritePerimeter = new Card();
        cardNonMemberWithWritePerimeter.publisher = "entity3";
        cardNonMemberWithWritePerimeter.publisherType = PublisherTypeEnum.ENTITY;
        cardNonMemberWithWritePerimeter.process = "PROCESS_CARD_USER";
        cardNonMemberWithWritePerimeter.state = "STATE1";

        // card published by an entity the user does NOT belong to, with no matching perimeter at all
        Card cardNonMemberNoPerimeter = new Card();
        cardNonMemberNoPerimeter.publisher = "entity3";
        cardNonMemberNoPerimeter.publisherType = PublisherTypeEnum.ENTITY;
        cardNonMemberNoPerimeter.process = "process1";
        cardNonMemberNoPerimeter.state = "state1";

        User adminUser = new User();
        adminUser.setLogin("dummyUser");
        CurrentUserWithPerimeters adminCurrentUser = new CurrentUserWithPerimeters();
        adminCurrentUser.setUserData(adminUser);
        adminCurrentUser.setPermissions(Arrays.asList(org.opfab.common.users.PermissionEnum.ADMIN));
        adminCurrentUser.setComputedPerimeters(new ArrayList<>());

        User readOnlyUser = new User();
        readOnlyUser.setLogin("dummyUser");
        CurrentUserWithPerimeters readOnlyCurrentUser = new CurrentUserWithPerimeters();
        readOnlyCurrentUser.setUserData(readOnlyUser);
        readOnlyCurrentUser.setPermissions(Arrays.asList(org.opfab.common.users.PermissionEnum.READONLY));
        readOnlyCurrentUser.setComputedPerimeters(new ArrayList<>());

        // ADMIN is always allowed, whatever the card and the check flags
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardFromOtherUser, adminCurrentUser,
                true, true)).isEqualTo(DeletionPermission.ALLOWED);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardNonMemberNoPerimeter,
                adminCurrentUser, true, true)).isEqualTo(DeletionPermission.ALLOWED);

        // READONLY is never allowed, whatever the card and the check flags
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardFromUser, readOnlyCurrentUser,
                true, true)).isEqualTo(DeletionPermission.READ_ONLY);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardMemberWithWritePerimeter,
                readOnlyCurrentUser, false, false)).isEqualTo(DeletionPermission.READ_ONLY);

        // non ENTITY cards : only the publisher (or representative) matters, flags have no effect
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardFromUser, currentUserWithPerimeters,
                true, true)).isEqualTo(DeletionPermission.ALLOWED);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardFromOtherUser,
                currentUserWithPerimeters, true, true)).isEqualTo(DeletionPermission.LOGIN_MISMATCH);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardWithRepresentative,
                currentUserWithPerimeters, true, true)).isEqualTo(DeletionPermission.ALLOWED);

        // representative (EXTERNAL) takes precedence over publisherType ENTITY : login match on the representative
        // is enough, entity membership of the publisher is not required
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(
                cardEntityPublisherWithMatchingExternalRepresentative, currentUserWithPerimeters, true, true))
                .isEqualTo(DeletionPermission.ALLOWED);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(
                cardEntityPublisherWithNonMatchingExternalRepresentative, currentUserWithPerimeters, true, true))
                .isEqualTo(DeletionPermission.LOGIN_MISMATCH);

        // representative of type ENTITY : same membership/perimeter rule as publisherType ENTITY, applied to the
        // representative entity instead of the publisher
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(
                cardWithEntityRepresentativeUserIsMemberOf, currentUserWithPerimeters, true, true))
                .isEqualTo(DeletionPermission.ALLOWED);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(
                cardWithEntityRepresentativeUserIsNotMemberOf, currentUserWithPerimeters, true, true))
                .isEqualTo(DeletionPermission.NOT_ENTITY_MEMBER);

        // ENTITY cards, both checks enabled (default behaviour) : entity membership AND perimeter write rights
        // are both required
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardMemberWithWritePerimeter,
                currentUserWithPerimeters, true, true)).isEqualTo(DeletionPermission.ALLOWED);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardMemberWithReadOnlyPerimeter,
                currentUserWithPerimeters, true, true)).isEqualTo(DeletionPermission.NO_WRITE_PERIMETER);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardNonMemberWithWritePerimeter,
                currentUserWithPerimeters, true, true)).isEqualTo(DeletionPermission.NOT_ENTITY_MEMBER);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardNonMemberNoPerimeter,
                currentUserWithPerimeters, true, true)).isEqualTo(DeletionPermission.NOT_ENTITY_MEMBER);

        // ENTITY cards, entity membership check disabled : the membership is no longer required,
        // only the perimeter rights (when checked) decide
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardNonMemberWithWritePerimeter,
                currentUserWithPerimeters, true, false)).isEqualTo(DeletionPermission.ALLOWED);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardNonMemberNoPerimeter,
                currentUserWithPerimeters, true, false)).isEqualTo(DeletionPermission.NO_WRITE_PERIMETER);

        // ENTITY cards, perimeter check disabled : the perimeter rights are no longer required,
        // only the entity membership (when checked) decides
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardMemberWithReadOnlyPerimeter,
                currentUserWithPerimeters, false, true)).isEqualTo(DeletionPermission.ALLOWED);
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardNonMemberWithWritePerimeter,
                currentUserWithPerimeters, false, true)).isEqualTo(DeletionPermission.NOT_ENTITY_MEMBER);

        // ENTITY cards, both checks disabled : the card is always accepted
        assertThat(cardPermissionControlService.isUserAllowedToDeleteThisCard(cardNonMemberNoPerimeter,
                currentUserWithPerimeters, false, false)).isEqualTo(DeletionPermission.ALLOWED);
    }
}
