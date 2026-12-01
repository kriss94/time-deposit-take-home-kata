package org.ikigaidigital.adapter.web

import org.assertj.core.api.Assertions.assertThat
import org.ikigaidigital.TestcontainersConfiguration
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.client.RestTestClient
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

// Same configuration as TimeDepositApiTest, so both share one cached context and container.
// That test leaves the database in any state: do not read data here without your own @Sql setup.
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(TestcontainersConfiguration::class)
class OpenApiContractTest @Autowired constructor(@LocalServerPort port: Int) {

    private val spec: JsonNode = JsonMapper().readTree(
        RestTestClient.bindToServer().baseUrl("http://localhost:$port").build()
            .get().uri("/v3/api-docs").exchange()
            .expectStatus().isOk
            .expectBody(String::class.java).returnResult().responseBody,
    )

    @Test
    fun `the API exposes exactly two business endpoints - list deposits and update all balances`() {
        val methodsByPath = spec.path("paths").properties().associate { (path, item) ->
            path to item.propertyNames().toSet()
        }

        assertThat(methodsByPath).isEqualTo(
            mapOf(
                "/time-deposits" to setOf("get"),
                "/time-deposits/balance-updates" to setOf("post"),
            ),
        )
    }

    @Test
    fun `updating all balances takes no request body and answers 204 No Content`() {
        val post = spec.path("paths").path("/time-deposits/balance-updates").path("post")

        assertThat(post.has("requestBody")).isFalse()
        assertThat(post.path("responses").propertyNames()).containsExactly("204")
    }
}
