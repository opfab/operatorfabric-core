/* Copyright (c) 2023-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

import express, {NextFunction, Request, Response} from 'express';
import {expressjwt} from 'express-jwt';
import bodyParser from 'body-parser';
import config from 'config';

import ReminderService from './domain/application/reminderService';
import CardsReminderOpfabServicesInterface from './domain/server-side/cardsReminderOpfabServicesInterface';
import CardsReminderService from './domain/client-side/cardsReminderService';
import {RRuleReminderService} from './domain/application/rruleReminderService';
import RemindDatabaseService from './domain/server-side/remindDatabaseService';
import AuthorizationService from './common/server-side/authorizationService';
import * as Logger from './common/server-side/logger';
import {buildJwtVerificationKey} from './common/server-side/jwtIssuersUtils';

const app = express();
app.disable('x-powered-by');

app.use(bodyParser.json());

const jwksUri: string | undefined = config.has('operatorfabric.security.oauth2.resourceserver.jwt.jwk-set-uri')
    ? config.get('operatorfabric.security.oauth2.resourceserver.jwt.jwk-set-uri')
    : undefined;
const jwtIssuerProviders = config.has('operatorfabric.security.oauth2.resourceserver.jwt.providers')
    ? config.get('operatorfabric.security.oauth2.resourceserver.jwt.providers')
    : undefined;
app.use(
    /\/((?!healthcheck).)*/, // Token verification activated except for healthcheck request
    async (req: any, res: any, next: NextFunction) =>
        expressjwt({
            secret: buildJwtVerificationKey(jwksUri, jwtIssuerProviders as any),
            algorithms: ['RS256']
        })(req, res, next)
);

app.use(express.static('public'));

const defaultLogLevel = config.get('operatorfabric.logConfig.logLevel');
const adminPort: string = config.get('operatorfabric.cardsReminder.adminPort');

const activeOnStartUp: boolean = config.get('operatorfabric.cardsReminder.activeOnStartup');

const logger = Logger.getLogger();

const remindDatabaseService = new RemindDatabaseService()
    .setMongoDbConfiguration(config.get('operatorfabric.mongodb'))
    .setRemindersCollection('reminders')
    .setLogger(logger);

const reminderService = new ReminderService().setLogger(logger).setDatabaseService(remindDatabaseService);

const rRuleRemindDatabaseService = new RemindDatabaseService()
    .setMongoDbConfiguration(config.get('operatorfabric.mongodb'))
    .setRemindersCollection('rrule_reminders')
    .setLogger(logger);

const rruleReminderService = new RRuleReminderService()
    .setLogger(logger)
    .setDatabaseService(rRuleRemindDatabaseService);

const opfabServicesInterface = new CardsReminderOpfabServicesInterface()
    .setLogin(config.get('operatorfabric.internalAccount.login'))
    .setPassword(config.get('operatorfabric.internalAccount.password'))
    .setOpfabCardsPublicationUrl(config.get('operatorfabric.servicesUrls.cardsPublication'))
    .setOpfabUsersUrl(config.get('operatorfabric.servicesUrls.users'))
    .setOpfabGetTokenUrl(config.get('operatorfabric.servicesUrls.authToken'))
    .setLogger(logger)
    .setEventBusConfiguration(config.get('operatorfabric.rabbitmq'))
    .addListener(rruleReminderService)
    .addListener(reminderService);

const authorizationService = new AuthorizationService()
    .setOpfabServicesInterface(opfabServicesInterface)
    .setLoginClaim(config.get('operatorfabric.security.jwt.login-claim'))
    .setLogger(logger);

const cardsReminderService = new CardsReminderService(
    opfabServicesInterface,
    rruleReminderService,
    reminderService,
    remindDatabaseService,
    config.get('operatorfabric.cardsReminder.checkPeriodInSeconds'),
    logger
);

const processAdminRequest = (req: Request, res: Response, requestProcessor: Function) => {
    authorizationService
        .isAdminUser(req)
        .then((isAdmin) => {
            if (isAdmin) {
                requestProcessor(req, res);
            } else {
                authorizationService.handleUnauthorizedAccess(req, res);
            }
        })
        .catch((err) => {
            logger.error(`Error processing request ${req.url}: ${err}`);
            res.status(500).send();
        });
};

app.get('/status', (req, res) => {
    processAdminRequest(req, res, () => res.send(cardsReminderService.isActive()));
});

app.get('/start', (req, res) => {
    processAdminRequest(req, res, () => {
        logger.info('Start card reminder service asked');
        cardsReminderService.start();
        res.send('Start service');
    });
});

app.get('/stop', (req, res) => {
    processAdminRequest(req, res, () => {
        logger.info('Stop card reminder service asked');
        cardsReminderService.stop();
        res.send('Stop service');
    });
});

app.get('/reset', (req, res) => {
    processAdminRequest(req, res, () => {
        logger.info('Reset card reminder service asked');
        cardsReminderService.reset().catch((err) => {
            logger.error('Error resetting service in GET /start' + err);
        });
        res.send('Reset service');
    });
});

app.get('/logLevel', (req, res) => {
    processAdminRequest(req, res, () => res.send(Logger.getLogLevel()));
});

app.post('/logLevel', (req, res) => {
    processAdminRequest(req, res, () => {
        logger.info('Set log level: ' + JSON.stringify(req.body));
        const level: string =
            req.body.configuredLevel == null ? defaultLogLevel : req.body.configuredLevel.toLowerCase();
        if (Logger.setLogLevel(level)) {
            res.contentType('text/plain').send(Logger.getLogLevel());
        } else {
            res.status(400).send('Bad log level');
        }
    });
});

app.get('/healthcheck', (req, res) => {
    res.send();
});

app.use(function (err: any, req: any, res: any, next: any): void {
    if (err.name === 'UnauthorizedError') {
        logger.warn('SECURITY : try to access resource ' + req.originalUrl + ' without valid token');
        res.status(401).send('Invalid token');
    } else {
        logger.error('Caught error ' + err);
        next(err);
    }
});

app.listen(adminPort, () => {
    logger.info(`Opfab cards reminder service listening on port ${adminPort}`);
});

opfabServicesInterface.startListener();

async function start(): Promise<void> {
    await remindDatabaseService.connectToMongoDB();
    await rRuleRemindDatabaseService.connectToMongoDB();
    if (activeOnStartUp) {
        cardsReminderService.start();
    }
    logger.info('Application started');
}

start().catch((err) => logger.error('Impossible to start' + err));
