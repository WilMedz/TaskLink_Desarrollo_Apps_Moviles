package com.example.tasklink.data.repository

import com.example.tasklink.data.Tarea
import com.example.tasklink.data.TareaApiService
import com.google.gson.Gson
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RetrofitTareaRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: RetrofitTareaRepository

    private val gson = Gson()

    private fun tarea(id: String? = "task-1") = Tarea(
        id = id,
        titulo = "Resolver ejercicios",
        descripcion = "Ejercicios de práctica",
        fechaVencimiento = "2027-12-15",
        curso = "course-1",
        seccion = "section-1",
        estado = "PENDIENTE"
    )

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()

        val apiService = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TareaApiService::class.java)

        repository = RetrofitTareaRepository(apiService)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun listar_usesCorrectPathAndParsesJson() = runBlocking {
        val expected = tarea()

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(gson.toJson(listOf(expected)))
        )

        val result = repository.listarPorSeccion("section-1")

        assertEquals(listOf(expected), result)

        val request = server.takeRequest(5, TimeUnit.SECONDS)
        assertNotNull(request)

        assertEquals("GET", request!!.method)
        assertEquals(
            "/api/tareas/seccion?seccion=section-1",
            request.path
        )
    }

    @Test
    fun registrar_sendsJsonAndParsesCreatedTask() = runBlocking {
        val draft = tarea(id = null)
        val created = tarea(id = "server-task-1")

        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .setBody(gson.toJson(created))
        )

        val result = repository.registrar(draft)

        assertEquals(created, result)

        val request = server.takeRequest(5, TimeUnit.SECONDS)
        assertNotNull(request)

        assertEquals("POST", request!!.method)
        assertEquals("/api/tareas", request.path)

        val sent = gson.fromJson(
            request.body.readUtf8(),
            Tarea::class.java
        )

        assertEquals(draft, sent)
    }

    @Test
    fun eliminar_accepts204WithoutBody() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(204)
        )

        repository.eliminar("task-1")

        val request = server.takeRequest(5, TimeUnit.SECONDS)
        assertNotNull(request)

        assertEquals("DELETE", request!!.method)
        assertEquals("/api/tareas/task-1", request.path)
    }

    @Test
    fun unauthorizedResponse_producesSessionError() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(401)
        )

        try {
            repository.listarPorSeccion("section-1")
            fail("Debió rechazar la respuesta 401.")
        } catch (exception: RemoteTareaException) {
            assertEquals(
                "Tu sesión no es válida. Inicia sesión nuevamente.",
                exception.message
            )
        }
    }

    @Test
    fun nullListResponse_isRejected() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("null")
        )

        try {
            repository.listarPorSeccion("section-1")
            fail("Debió rechazar una lista nula.")
        } catch (exception: RemoteTareaException) {
            assertEquals(
                "El servidor no devolvió una lista de tareas válida.",
                exception.message
            )
        }
    }
}