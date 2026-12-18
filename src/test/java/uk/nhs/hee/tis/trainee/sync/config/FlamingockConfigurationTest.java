/*
 * The MIT License (MIT)
 *
 * Copyright 2026 Crown Copyright (Health Education England)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package uk.nhs.hee.tis.trainee.sync.config;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.mockito.Mockito.mock;

import io.flamingock.store.mongodb.sync.MongoDBSyncAuditStore;
import io.flamingock.targetsystem.mongodb.springdata.MongoDBSpringDataTargetSystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

class FlamingockConfigurationTest {

  private FlamingockConfiguration configuration;

  @BeforeEach
  void setUp() {
    configuration = new FlamingockConfiguration();
  }

  @Test
  void shouldProvideTargetSystem() {
    MongoTemplate mongoTemplate = mock(MongoTemplate.class);

    MongoDBSpringDataTargetSystem targetSystem = configuration.targetSystem(mongoTemplate);

    assertThat("Unexpected target system.", targetSystem, notNullValue());
    assertThat("Unexpected target system ID.", targetSystem.getId(), is("mongo-main"));
    assertThat("Unexpected mongo template.", targetSystem.getMongoTemplate(),
        sameInstance(mongoTemplate));
  }

  @Test
  void shouldProvideAuditStore() {
    MongoDBSpringDataTargetSystem targetSystem = mock(MongoDBSpringDataTargetSystem.class);

    MongoDBSyncAuditStore auditStore = configuration.auditStore(targetSystem);

    assertThat("Unexpected audit store.", auditStore, notNullValue());
  }
}
