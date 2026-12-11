package org.fuin.porelo.agent.impl.omp;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.fuin.porelo.agent.api.AnswerUsage;
import org.fuin.porelo.agent.wire.UsageReaders;
import org.junit.jupiter.api.Test;

/**
 * Porelo knows no provider's wire format: the usage of Oh My Pi's answers is read here, from what
 * Porelo's proxy saw. Oh My Pi speaks Responses for most model ids. The answers are written from
 * the providers' documentation, with synthetic values.
 */
class OmpUsageTest {

    private final OmpAgent agent = new OmpAgent();

    @Test
    void readsAWholeResponsesAnswer() {

        final AnswerUsage usage =
                agent.readUsage(
                        "/api/v1/responses",
                        "{\"model\":\"asked-model\"}",
                        false,
                        List.of(
                                "{\"model\":\"answered-model\",\"status\":\"completed\","
                                        + "\"output\":[{\"type\":\"function_call\",\"name\":\"read\"}],"
                                        + "\"usage\":{\"input_tokens\":100,\"output_tokens\":20,"
                                        + "\"input_tokens_details\":{\"cached_tokens\":30},"
                                        + "\"output_tokens_details\":{\"reasoning_tokens\":5}}}"),
                        200,
                        Map.of());

        assertThat(usage).as("a generating request is read").isNotNull();
        assertThat(usage.modelAsked())
                .as("the model the request asked for")
                .isEqualTo("asked-model");
        assertThat(usage.modelAnswered())
                .as("the model the answer names")
                .isEqualTo("answered-model");
        assertThat(
                        Arrays.asList(
                                usage.input(),
                                usage.cacheRead(),
                                usage.output(),
                                usage.reasoning()))
                .as("the counts the answer reports")
                .containsExactly(70L, 30L, 20L, 5L);
        assertThat(usage.tools()).as("the tools called").containsExactly(Map.entry("read", 1L));
        assertThat(usage.complete()).as("whether the answer ended").isTrue();
    }

    @Test
    void readsAResponsesStream() {

        final AnswerUsage usage =
                agent.readUsage(
                        "/api/v1/responses",
                        "{\"stream\":true}",
                        true,
                        List.of(
                                "event: response.output_item.added\ndata: {\"type\":"
                                        + "\"response.output_item.added\",\"output_index\":0,"
                                        + "\"item\":{\"type\":\"function_call\",\"name\":\"shell\"}}",
                                "event: response.completed\ndata: {\"type\":\"response.completed\","
                                        + "\"response\":{\"model\":\"m\",\"status\":\"completed\","
                                        + "\"usage\":{\"input_tokens\":9,\"output_tokens\":4}}}"),
                        200,
                        Map.of());

        assertThat(usage).as("a generating request is read").isNotNull();
        assertThat(Arrays.asList(usage.input(), usage.output()))
                .as("the counts the answer reports")
                .containsExactly(9L, 4L);
        assertThat(usage.tools()).as("the tools called").containsExactly(Map.entry("shell", 1L));
        assertThat(usage.complete()).as("whether the answer ended").isTrue();
        assertThat(usage.error()).as("whether the answer is an error").isFalse();
    }

    @Test
    void anErrorEventIsAnError() {

        final AnswerUsage usage =
                agent.readUsage(
                        "/api/v1/responses",
                        "{\"stream\":true}",
                        true,
                        List.of(
                                "event: error\ndata: {\"type\":\"error\",\"message\":\"overloaded\"}"),
                        200,
                        Map.of());

        assertThat(usage).as("a generating request is read").isNotNull();
        assertThat(usage.error()).as("whether the answer is an error").isTrue();
        assertThat(usage.complete()).as("whether the answer ended").isFalse();
    }

    @Test
    void answersASpentOpenRouterBalanceAsTheLimitReachedWithoutAReset() {

        // A spent balance stops the agent until it is topped up; OpenRouter names no time for that.
        final AnswerUsage usage =
                agent.readUsage(
                        "/api/v1/responses",
                        "{\"model\":\"asked-model\"}",
                        false,
                        List.of(
                                "{\"error\":{\"code\":402,\"message\":"
                                        + "\"Insufficient credits. Add more using the account page.\"}}"),
                        402,
                        Map.of());

        assertThat(usage).as("a refused generating request is read").isNotNull();
        assertThat(usage.limitReached()).as("a spent balance is the limit reached").isTrue();
        assertThat(usage.limitResets()).as("no reset is guessed").isNull();
    }

    @Test
    void answersNoLimitForAShortOpenRouterRateLimit() {

        final AnswerUsage usage =
                agent.readUsage(
                        "/api/v1/responses",
                        "{\"model\":\"asked-model\"}",
                        false,
                        List.of("{\"error\":{\"code\":429,\"message\":\"Rate limit exceeded\"}}"),
                        429,
                        Map.of());

        assertThat(usage).as("a refused generating request is read").isNotNull();
        assertThat(usage.limitReached()).as("a short rate limit is no usage limit").isNull();
        assertThat(usage.limitResets()).as("no reset is guessed").isNull();
    }

    @Test
    void answersNoLimitForANormalAnswer() {

        final AnswerUsage usage =
                agent.readUsage(
                        "/v1/messages",
                        "{}",
                        false,
                        List.of(
                                "{\"model\":\"m\",\"usage\":{\"input_tokens\":7,\"output_tokens\":2}}"),
                        200,
                        Map.of());

        assertThat(usage).as("a generating request is read").isNotNull();
        assertThat(usage.limitReached()).as("a normal answer reaches no limit").isNull();
    }

    @Test
    void declaresTheUnifiedLimitHeadersForAnthropic() {

        // Porelo passes on only declared headers, and Anthropic's limit is told by these two alone.
        assertThat(agent.definition().usage().headers())
                .as("the headers that tell Anthropic's usage limit apart")
                .contains(
                        "anthropic-ratelimit-unified-status", "anthropic-ratelimit-unified-reset");
    }

    @Test
    void answersGooglesExhaustedQuotaAndItsReset() {

        final AnswerUsage usage =
                agent.readUsage(
                        "/v1beta/models/m:generateContent",
                        "{}",
                        false,
                        List.of(
                                "{\"error\":{\"code\":429,\"status\":\"RESOURCE_EXHAUSTED\","
                                        + "\"message\":\"You have exhausted your capacity on this model.\","
                                        + "\"details\":[{\"@type\":\"type.googleapis.com/google.rpc.ErrorInfo\","
                                        + "\"reason\":\"QUOTA_EXHAUSTED\",\"domain\":\"cloudcode-pa.googleapis.com\","
                                        + "\"metadata\":{\"model\":\"m\",\"quotaResetDelay\":\"3600s\","
                                        + "\"quotaResetTimeStamp\":\"2025-12-11T09:00:00Z\"}},"
                                        + "{\"@type\":\"type.googleapis.com/google.rpc.RetryInfo\","
                                        + "\"retryDelay\":\"3600s\"}]}}"),
                        429,
                        Map.of());

        assertThat(usage).as("a refused generating request is read").isNotNull();
        assertThat(usage.limitReached()).as("an exhausted quota is the limit reached").isTrue();
        assertThat(usage.limitResets())
                .as("the reset Google names")
                .isEqualTo("2025-12-11T09:00:00Z");
    }

    @Test
    void readsNothingOfARequestThatGeneratesNothing() {

        assertThat(agent.readUsage("/v1/models", "{}", false, List.of("{}"), 200, Map.of()))
                .as("a request that generates nothing is not read")
                .isNull();
    }

    @Test
    void declaresTheRequestsPoreloObservesAsTheReadersKnowThem() {

        // Without the declaration Porelo observes no request, and every usage is unknown.
        assertThat(agent.definition().usage())
                .as("the declaration is the readers' own")
                .isEqualTo(UsageReaders.declaration());
        assertThat(agent.definition().usage().paths())
                .as("the requests this agent sends are observed")
                .contains(
                        "/chat/completions",
                        "/responses",
                        "/v1/messages",
                        ":generateContent",
                        ":streamGenerateContent");
    }
}
