package org.test

import io.javalin.Javalin
import io.javalin.http.servlet.JavalinServlet
import jakarta.servlet.annotation.WebServlet
import jakarta.servlet.http.HttpServlet
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse

/**
 * A demo REST endpoints called by [RestClient]. To test tat everything works,
 * run this from terminal: `curl http://localhost:8080/rest` - should print
 * "Hello".
 */
@WebServlet(
    urlPatterns = ["/rest/*"],
    name = "MyRestServlet",
    asyncSupported = false
)
class MyRestServlet : HttpServlet() {
    // Not Javalin.javalinServlet(): with Jetty websockets on the classpath it returns
    // Javalin's websocket servlet, which only works once Jetty's container has initialized it.
    val javalin = JavalinServlet(Javalin.create { config ->
        // We never start Javalin's own Jetty, so it would warn "you never started it" after 5s.
        config.startup.startupWatcherEnabled = false
        config.routes
            .get("/rest") { ctx -> ctx.result("Hello!") }
            .get("/rest/tickets/available") { ctx ->
                Thread.sleep(serviceDurationMs) // simulate delay
                ctx.result("25")
            }
            .post("/rest/tickets/purchase") { _ ->
                Thread.sleep(serviceDurationMs) // simulate delay
                println(
                    """
                ===================
                PURCHASED
                ===================
            """.trimIndent()
                )
            }
    }.unsafe)

    override fun service(req: HttpServletRequest, resp: HttpServletResponse) {
        javalin.service(req, resp)
    }

    companion object {
        var serviceDurationMs = 1000L
    }
}
