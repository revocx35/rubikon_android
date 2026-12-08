package io.github.revocx35.rubikon.core

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** The API contract as `app/api.py` implements it (paths, bodies, error text, the ping probe). */
class ApiClientTest {
    private lateinit var server: MockWebServer
    private lateinit var api: ApiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = ApiClient(OkHttpClient(), parseServerUrl(server.url("/").toString())!!)
    }

    @After
    fun tearDown() = server.close()

    private fun json(body: String, code: Int = 200) =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    @Test
    fun probeAcceptsRubikonAndRejectsAnotherApp() = runBlocking {
        server.enqueue(json("""{"ok":true,"app":"rubikon"}"""))
        assertTrue(api.probe().isRubikon)
        assertEquals("/api/ping", server.takeRequest().target)

        server.enqueue(json("""{"ok":true,"app":"geran"}"""))
        try {
            api.probe()
            fail("a foreign app must be rejected")
        } catch (e: ApiException) {
            assertEquals(ApiException.NOT_RUBIKON, e.code)
        }
    }

    @Test
    fun statusParsesTheDashboardShape() = runBlocking {
        server.enqueue(
            json(
                """{"ok":true,"busy":true,"current_job":"j_1","current_message":"answering question 2",
                "queued":1,"running":1,"model":"gpt-4o-mini","provider":"openai","model_configured":true,
                "max_minutes":45,"extension_version":"1.1.0","uptime_seconds":90,
                "homework":{"discovered":2,"queued":1,"submitted":0,"ready":0,"finished":4}}""",
            ),
        )
        val status = api.status()
        assertTrue(status.busy)
        assertEquals("j_1", status.current_job)
        assertTrue(status.model_configured)
        assertEquals(2, status.homework.discovered)
        assertEquals("gpt-4o-mini", status.model)
    }

    @Test
    fun createJobSendsUrlAndLabel() = runBlocking {
        server.enqueue(json("""{"ok":true,"job":{"job_id":"j_9","url":"https://edpuzzle.com/assignments/a/watch","state":"queued","label":"Biology","created_at":1761400100}}"""))
        val job = api.createJob("https://edpuzzle.com/assignments/a/watch", "Biology").job!!
        assertEquals("j_9", job.id)
        assertTrue(job.isRunning)
        assertEquals("Biology", job.title)
        val req = server.takeRequest()
        assertEquals("/api/jobs", req.target)
        assertEquals("POST", req.method)
        assertTrue(req.body!!.utf8().contains("\"label\":\"Biology\""))
        assertEquals("http://${server.hostName}:${server.port}", req.headers["Origin"])
    }

    @Test
    fun homeworkListKeepsStatesAndReview() = runBlocking {
        server.enqueue(
            json(
                """{"ok":true,"homework":[{"homework_id":"hw_1","title":"Essay","state":"revise","verdict":"revise",
                "review":{"notes":"too long","problems":[{"where":"Q2","issue":"wrong working","fix":"redo it"}]},
                "has_pdf":true,"submission_pages":2,"submission_url":"/api/homework/hw_1/submission.pdf",
                "user_note":"shorten it","revision":2,"max_revisions":6}]}""",
            ),
        )
        val hw = api.homework().homework.single()
        assertEquals("revise", hw.state)
        assertTrue(hw.canChange)
        assertTrue(hw.canReview)
        assertFalse(hw.canFinish)
        assertEquals("redo it", hw.review!!.problems.single().fix)
        assertEquals("shorten it", hw.user_note)
    }

    @Test
    fun serverDetailTextBecomesTheUserMessage() = runBlocking {
        server.enqueue(json("""{"detail":"Upload the finished file only after the review passed."}""", 409))
        try {
            api.finishHomework("hw_1")
            fail("409 must throw")
        } catch (e: ApiException) {
            assertEquals(409, e.status)
            assertEquals("Upload the finished file only after the review passed.", e.userMessage)
        }
    }

    @Test
    fun unauthorizedTellsTheControllerToSignOutAgain() = runBlocking {
        var fired = false
        api.onUnauthorized = { fired = true }
        server.enqueue(json("""{"detail":"unauthorized"}""", 401))
        runCatching { api.status() }
        assertTrue(fired)
    }

    @Test
    fun uploadIsMultipartWithTheFilePart() = runBlocking {
        server.enqueue(json("""{"ok":true,"homework":{"homework_id":"hw_2","state":"uploaded"}}"""))
        api.uploadFinished("hw_2", "essay.pdf", byteArrayOf(1, 2, 3))
        val req = server.takeRequest()
        assertEquals("/api/homework/hw_2/upload", req.target)
        val body = req.body!!.utf8()
        assertTrue(body.contains("name=\"file\"; filename=\"essay.pdf\""))
    }

    @Test
    fun parseServerUrlOnlyAcceptsHttpAddresses() {
        assertEquals("https://rubikon.mikoyan.men/", parseServerUrl("rubikon.mikoyan.men")!!.toString())
        assertEquals("http://192.168.1.5:8080/", parseServerUrl("http://192.168.1.5:8080/api/status")!!.toString())
        assertEquals(null, parseServerUrl("user:pass@host"))
        assertEquals(null, parseServerUrl("not a url"))
    }
}
