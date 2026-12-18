/*
 * The MIT License (MIT)
 *
 * Copyright 2026 Crown Copyright (NHS England)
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

import io.flamingock.store.mongodb.sync.MongoDBSyncAuditStore;
import io.flamingock.targetsystem.mongodb.springdata.MongoDBSpringDataTargetSystem;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;

/**
 * Configuration for Flamingock database migration tool.
 */
@Configuration
public class FlamingockConfiguration {

  /**
   * Creates a MongoDBSpringDataTargetSystem bean for Flamingock to use as the target system for
   * database migrations.
   *
   * @param mongoTemplate The MongoTemplate to use for connecting to the MongoDB database.
   * @return A MongoDBSpringDataTargetSystem instance for Flamingock to use as the target system for
   *     database migrations.
   */
  @Bean
  public MongoDBSpringDataTargetSystem targetSystem(MongoTemplate mongoTemplate) {
    return new MongoDBSpringDataTargetSystem("mongo-main", mongoTemplate);
  }

  /**
   * Creates a MongoDBSyncAuditStore bean for auditing database migrations.
   *
   * @param targetSystem The target system for the MongoDBSyncAuditStore.
   * @return A MongoDBSyncAuditStore instance for auditing database migrations.
   */
  @Bean
  public MongoDBSyncAuditStore auditStore(MongoDBSpringDataTargetSystem targetSystem) {
    return MongoDBSyncAuditStore.from(targetSystem);
  }
}
