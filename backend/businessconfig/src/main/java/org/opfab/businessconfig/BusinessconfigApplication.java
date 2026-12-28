/* Copyright (c) 2018-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.businessconfig;

import org.opfab.configuration.oauth.JwtIssuersResolverConfiguration;
import org.opfab.configuration.oauth.UserServiceCacheImpl;
import org.opfab.useractiontracing.UserActionLogsConfiguration;
import org.opfab.useractiontracing.mongo.LastUserActionRepositoryImpl;
import org.opfab.utilities.eventbus.rabbit.RabbitEventBus;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.opfab.useractiontracing.mongo.UserActionLogRepositoryImpl;

@SpringBootApplication
@Import({ RabbitEventBus.class, UserServiceCacheImpl.class, JwtIssuersResolverConfiguration.class,
          UserActionLogsConfiguration.class, UserActionLogRepositoryImpl.class,
          LastUserActionRepositoryImpl.class })
public class BusinessconfigApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext ctx = SpringApplication.run(BusinessconfigApplication.class, args);
        assert (ctx != null);
    }

}
