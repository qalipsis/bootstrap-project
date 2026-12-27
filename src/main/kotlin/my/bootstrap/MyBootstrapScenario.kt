package my.bootstrap

import io.netty.handler.codec.http.HttpHeaderValues
import io.netty.handler.codec.http.HttpMethod
import io.qalipsis.api.annotations.Scenario
import io.qalipsis.api.annotations.ScenarioParameter
import io.qalipsis.api.executionprofile.stages
import io.qalipsis.api.scenario.scenario
import io.qalipsis.api.steps.returns
import io.qalipsis.api.steps.verify
import io.qalipsis.plugins.netty.configuration.defaults
import io.qalipsis.plugins.netty.http.response.HttpResponse
import io.qalipsis.plugins.netty.http.spec.http
import io.qalipsis.plugins.netty.netty
import io.qalipsis.plugins.netty.socket.ConnectionStrategyType
import io.qalipsis.plugins.netty.tcp.ConnectionAndRequestResult
import java.time.Duration

/**
 * Example scenario that runs out-of-the-box against the public httpbin.org service.
 *
 * Pipeline:
 *   1. Spawn a small population of virtual users ("minions") in two staged ramps.
 *   2. Each minion produces a payload and POSTs it to https://httpbin.org/post.
 *   3. Each minion verifies the HTTP response status (200) so failures show up in the report.
 *
 * Replace the URL, payload and assertion with your own once you have run it once.
 * Browse https://github.com/qalipsis/qalipsis-examples for richer scenarios
 * (Kafka, JDBC, Cassandra, Mongo, gRPC, …) and https://qalipsis.io/docs for the full DSL.
 */
class MyBootstrapScenario {

    @Scenario(name = "my-new-scenario", description = "POSTs to httpbin.org and verifies the response", version = "0.1")
    fun myBootstrapScenario(
        @ScenarioParameter(
            "http.server.url", defaultValue = "https://httpbin.org", description = "URL of the tested server"
        ) httpServerUrl: String,
    ) {
        scenario {
            // Total virtual users that will execute the scenario.
            // Keep small for the first run, then crank it up.
            minionsCount = 10

            // Execution profile = how the load ramps up over time.
            // Two stages: 40 % of the minions over 5 s, then the remaining 60 % over 5 s.
            // The third argument is the resolution (period of each scheduling tick).
            profile {
                stages {
                    stage(40.0, 5_000, 10_000)
                    stage(60.0, 5_000, 10_000)
                }
            }

            // Defaults shared by every HTTP step in this scenario.
            // Override per-step inside `http { connect { url(...) } }` if needed.
            netty().defaults {
                httpConnection {
                    connectionStrategy {
                        shared = true
                        strategyType = ConnectionStrategyType.WARMUP
                    }
                    url(httpServerUrl)
                }
            }
        }
            // The pipeline starts here. Each step receives the previous step's output.
            .start()
            // Produce one payload per minion. `it` is the StepContext.
            .returns { "Hello from QALIPSIS minion ${it.minionId}" }
            // POST the payload to httpbin's /post echo endpoint.
            .netty()
            .http {
                name = "echo-post"
                report { reportErrors = true }
                request { _, body ->
                    simple(HttpMethod.POST, "/post")
                        .body(body, HttpHeaderValues.TEXT_PLAIN)
                }
            }
            // Verify the HTTP response — throw to mark the iteration as failed.
            // The http step emits ConnectionAndRequestResult<INPUT, HttpResponse<BODY>>; here input and body are String.
            // The explicit lambda type helps Kotlin resolve the verify generic.
            .verify { result: ConnectionAndRequestResult<String, HttpResponse<String>> ->
                val code = result.response?.status?.code()
                check(code == 200) { "expected HTTP 200, got $code" }
                val timeToLastByte = result.meters.timeToLastByte
                check(timeToLastByte != null && timeToLastByte < Duration.ofSeconds(1)) {
                    "expected HTTP response in 1s, got ${timeToLastByte?.toMillis()} ms"
                }
            }.configure {
                name = "verify-http-call"
            }
    }
}
