/* Copyright (c) 2018-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

import {Component, Input, OnDestroy, OnInit, inject, ChangeDetectionStrategy} from '@angular/core';
import {Card} from 'app/model/Card';
import {takeUntil} from 'rxjs/operators';
import {Observable, Subject} from 'rxjs';
import {ConfigService} from 'app/services/config/ConfigService';
import {EntitiesService} from '@ofServices/entities/EntitiesService';
import {ProcessesService} from '@ofServices/processes/ProcessesService';
import {DisplayContext} from 'app/model/DisplayContext';
import {GroupedLightCardsService} from '@ofServices/groupedLightCards/GroupedLightCardsService';
import {TypeOfStateEnum} from '@ofServices/processes/model/Processes';
import {SoundNotificationService} from '@ofServices/notifications/SoundNotificationService';
import {DateTimeFormatterService} from 'app/services/dateTimeFormatter/DateTimeFormatterService';
import {TranslateService} from '@ngx-translate/core';
import {Utilities} from '../../../utils/Utilities';
import {SelectedCardService} from '@ofServices/selectedCard/SelectedCardService';
import {GeoMapService} from '@ofServices/geoMap/GeoMapService';
import {NavigationService} from '@ofServices/navigation/NavigationService';

@Component({
    selector: 'of-light-card',
    templateUrl: './LightCardComponent.html',
    styleUrls: ['./LightCardComponent.scss'],
    // The component is not standalone to avoid circular dependencies
    // LightCardComponent is used in GroupedCardListComponent which is used in LightCardComponent
    // Solve this would require a lot of refactoring
    changeDetection: ChangeDetectionStrategy.Eager,
    /* eslint-disable-next-line @angular-eslint/prefer-standalone */
    standalone: false
})
export class LightCardComponent implements OnInit, OnDestroy {
    private readonly translateService = inject(TranslateService);

    @Input() public open = false;
    @Input() public groupedCardOpen = false;
    @Input() public selection: Observable<string>;
    @Input() public lightCard: Card;
    @Input() public displayUnreadIcon = true;
    @Input() displayContext: any = DisplayContext.REALTIME;

    protected _i18nPrefix: string;
    dateToDisplay: string;
    truncatedTitle: string;
    fromEntityOrUser = null;
    showExpiredLabel = true;
    expiredLabel = 'feed.lttdFinished';
    expirationDateToDisplay: string;

    showGroupedCardsIcon = false;
    groupedCardsVisible = true;
    hasGeoLocation;
    isGeoMapEnabled;

    private readonly ngUnsubscribe: Subject<void> = new Subject<void>();

    ngOnInit() {
        this._i18nPrefix = `${this.lightCard.process}.${this.lightCard.processVersion}.`;
        GroupedLightCardsService.computeEvent
            .pipe(takeUntil(this.ngUnsubscribe))
            .subscribe((x) => this.computeGroupedCardsIcon());
        this.computeFromEntityOrUser();
        this.computeDisplayedDate();
        this.computeLttdParams();
        this.computeDisplayedExpirationDate();
        this.truncatedTitle = Utilities.sliceForFormat(this.lightCard.titleTranslated, 130);
        this.hasGeoLocation = !!this.lightCard?.wktGeometry?.length;
        this.isGeoMapEnabled = ConfigService.getConfigValue('feed.geomap.enableMap', false);
    }

    computeLttdParams() {
        ProcessesService.queryProcess(this.lightCard.process, this.lightCard.processVersion).subscribe((process) => {
            const state = process.states.get(this.lightCard.state);
            if (state.type === TypeOfStateEnum.FINISHED) {
                this.showExpiredLabel = false;
            } else if (state.response) {
                this.expiredLabel = 'feed.responsesClosed';
            }
        });
    }

    computeFromEntityOrUser() {
        switch (this.lightCard.publisherType) {
            case 'ENTITY':
                this.fromEntityOrUser = EntitiesService.getEntityName(this.lightCard.publisher);
                break;
            case 'USER':
                this.fromEntityOrUser = this.lightCard.publisher;
                break;
            default:
                this.fromEntityOrUser = null;
        }
    }

    computeDisplayedDate() {
        switch (ConfigService.getConfigValue('feed.card.time.display', 'BUSINESS')) {
            case 'NONE':
                this.dateToDisplay = '';
                break;
            case 'LTTD':
                this.dateToDisplay = this.handleDate(this.lightCard.lttd);
                break;
            case 'PUBLICATION':
                this.dateToDisplay = this.handleDate(this.lightCard.publishDate);
                break;
            case 'BUSINESS_START':
                this.dateToDisplay = this.handleDate(this.lightCard.startDate);
                break;
            default:
                this.dateToDisplay = `${this.handleDate(this.lightCard.startDate)} - ${this.handleDate(
                    this.lightCard.endDate
                )}`;
        }
    }

    computeDisplayedExpirationDate() {
        this.expirationDateToDisplay = `${this.translateService.instant('feed.tips.expirationDate')}: ${this.handleDate(
            this.lightCard.expirationDate
        )}`;
    }

    private computeGroupedCardsIcon() {
        this.showGroupedCardsIcon =
            GroupedLightCardsService.isParentGroupCard(this.lightCard) &&
            GroupedLightCardsService.getChildCardsByTags(this.lightCard.tags).length !== 0;
    }

    getGroupedChildCards() {
        return GroupedLightCardsService.getChildCardsByTags(this.lightCard.tags);
    }

    handleDate(timeStamp: number): string {
        return DateTimeFormatterService.getFormattedDateAndTime(timeStamp);
    }

    public select($event) {
        $event.stopPropagation();
        // Fix for https://github.com/opfab/operatorfabric-core/issues/2994
        SoundNotificationService.clearOutstandingNotifications();
        if (this.open && GroupedLightCardsService.isParentGroupCard(this.lightCard)) {
            this.groupedCardsVisible = !this.groupedCardsVisible;
        } else {
            this.groupedCardsVisible = true;
        }
        if (this.displayContext !== DisplayContext.PREVIEW) NavigationService.navigateToCard(this.lightCard.id);
    }

    get isPreview(): boolean {
        return this.displayContext === DisplayContext.PREVIEW;
    }

    get i18nPrefix(): string {
        return this._i18nPrefix;
    }

    ngOnDestroy(): void {
        this.ngUnsubscribe.next();
        this.ngUnsubscribe.complete();
    }

    highlightOnMap(highlight: boolean) {
        if (this.isGeoMapEnabled) {
            GeoMapService.setHighlightedCard(this.lightCard?.id, highlight);
        }
    }

    zoomToLocation($event) {
        $event.stopPropagation();
        // Fix for https://github.com/opfab/operatorfabric-core/issues/2994
        SoundNotificationService.clearOutstandingNotifications();
        if (SelectedCardService.getSelectedCardId()) {
            SelectedCardService.clearSelectedCardId();
            NavigationService.navigateToGeoMapLocation(this.lightCard.id);
        } else GeoMapService.setZoomToLocation(this.lightCard?.id);
    }
}
