package uk.nhs.hee.tis.trainee.sync.migration;

import static io.flamingock.internal.common.core.response.data.ChangeStatus.ALREADY_APPLIED;
import static io.flamingock.internal.common.core.response.data.ChangeStatus.APPLIED;
import static io.flamingock.support.domain.AuditEntryDefinition.APPLIED;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsInRelativeOrder;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import com.redis.testcontainers.RedisContainer;
import io.awspring.cloud.autoconfigure.sqs.SqsAutoConfiguration;
import io.awspring.cloud.sqs.operations.SqsTemplate;
import io.flamingock.internal.common.core.error.FlamingockException;
import io.flamingock.internal.common.core.response.data.ChangeResult;
import io.flamingock.internal.common.core.response.data.ChangeStatus;
import io.flamingock.internal.common.core.response.data.ExecuteResponseData;
import io.flamingock.internal.common.core.response.data.StageResult;
import io.flamingock.internal.core.builder.AbstractChangeRunnerBuilder;
import io.flamingock.springboot.testsupport.FlamingockSpringBootTest;
import io.flamingock.springboot.testsupport.FlamingockSpringBootTestSupport;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import uk.nhs.hee.tis.trainee.sync.DockerImageNames;

/**
 * Tests that Flamingock runs Mongock change units and Flamingock changes as expected.
 */
@FlamingockSpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "flamingock.enabled=true")
@Testcontainers
@EnableAutoConfiguration(exclude = SqsAutoConfiguration.class)
class DatabaseMigrationIntegrationTest {

  @Container
  @ServiceConnection
  private static final MongoDBContainer mongoContainer = new MongoDBContainer(
      DockerImageNames.MONGO).withReplicaSet();

  @Container
  private static final RedisContainer redisContainer = new RedisContainer(DockerImageNames.REDIS);

  @DynamicPropertySource
  private static void registerRedisProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.data.redis.host", redisContainer::getHost);
    registry.add("spring.data.redis.port", () -> redisContainer.getMappedPort(6379));
  }

  @Autowired
  private FlamingockSpringBootTestSupport testSupport;

  @Autowired
  private AbstractChangeRunnerBuilder<?, ?> builderFromContext;

  @Autowired
  private MongoTemplate mongoTemplate;

  @MockitoBean
  private SqsTemplate sqsTemplate;

  private AtomicReference<ExecuteResponseData> result;

  @BeforeEach
  void setUp() {
    mongoTemplate.getDb().drop();

    result = new AtomicReference<>();
    builderFromContext.setPipelineCompletedListener(event -> result.set(event.getResult()));
  }

  @Test
  void shouldErrorOnMissingMigrationHistory() {
    testSupport
        .givenBuilderFromContext()
        .whenRun()
        .thenExpectException(FlamingockException.class, null)
        .verify();

    ExecuteResponseData responseData = result.get();
    assertThat("Unexpected result", responseData, nullValue());
  }

  @Test
  void shouldApplyOutstandingLegacyMigrations() {
    Document legacyBeforeEntry = new Document("executionId", "legacy-execution")
        .append("changeId", "copyProgrammeMembershipToCurriculumMembership_before")
        .append("author", "tis-trainee-team")
        .append("timestamp", new Date())
        .append("state", "EXECUTED")
        .append("type", "EXECUTION")
        .append("changeLogClass", CopyProgrammeMembershipToCurriculumMembership.class.getName())
        .append("changeSetMethod", "migrate")
        .append("executionMillis", 1L)
        .append("executionHostname", "localhost")
        .append("systemChange", false);
    Document legacyEntry = new Document("executionId", "legacy-execution")
        .append("changeId", "copyProgrammeMembershipToCurriculumMembership")
        .append("author", "tis-trainee-team")
        .append("timestamp", new Date())
        .append("state", "EXECUTED")
        .append("type", "EXECUTION")
        .append("changeLogClass", CopyProgrammeMembershipToCurriculumMembership.class.getName())
        .append("changeSetMethod", "migrate")
        .append("executionMillis", 1L)
        .append("executionHostname", "localhost")
        .append("systemChange", false);
    mongoTemplate.getCollection("mongockChangeLog")
        .insertMany(List.of(legacyBeforeEntry, legacyEntry));

    testSupport
        .givenBuilderFromContext()
        .whenRun()
        .thenExpectAuditFinalStateSequence(
            APPLIED("copyProgrammeMembershipToCurriculumMembership"),
            APPLIED("rebuildResponsibleOfficerTables")
        )
        .verify();

    ExecuteResponseData responseData = result.get();
    assertThat("Unexpected result", responseData, notNullValue());

    assertThat("Unexpected total stage count.", responseData.getTotalStages(), is(2));
    assertThat("Unexpected total change count.", responseData.getTotalChanges(), is(4));

    StageResult systemStage = getStageResult(responseData, "flamingock-system-stage");
    ChangeResult systemChange = systemStage.getChanges().get(0);
    assertThat("Unexpected change ID.", systemChange.getChangeId(),
        is("migration-mongock-to-flamingock-community"));
    assertThat("Unexpected change status", systemChange.getStatus(), is(ChangeStatus.APPLIED));

    StageResult legacyStage = getStageResult(responseData, "flamingock-legacy-stage");
    List<ChangeResult> legacyChanges = legacyStage.getChanges();

    assertThat("Unexpected changes.", legacyChanges, containsInRelativeOrder(
        allOf(
            hasProperty("changeId", is("copyProgrammeMembershipToCurriculumMembership_before")),
            hasProperty("status", is(ALREADY_APPLIED))
        ),
        allOf(
            hasProperty("changeId", is("copyProgrammeMembershipToCurriculumMembership")),
            hasProperty("status", is(ALREADY_APPLIED))
        ),
        allOf(
            hasProperty("changeId", is("rebuildResponsibleOfficerTables")),
            hasProperty("status", is(APPLIED))
        )
    ));
  }

  /**
   * Get the stage result for the given stage ID from the response data.
   *
   * @param responseData The response data containing the stage results.
   * @param stageId      The ID of the stage to retrieve.
   * @return The stage result for the given stage ID.
   * @throws IllegalStateException if no stage result is found for the given stage ID.
   */
  private StageResult getStageResult(ExecuteResponseData responseData, String stageId) {
    return responseData.getStages().stream()
        .filter(stageResult -> stageResult.getStageId().equals(stageId))
        .findFirst()
        .orElseThrow(
            () -> new IllegalStateException("No stage result found for stage ID: " + stageId));

  }
}
