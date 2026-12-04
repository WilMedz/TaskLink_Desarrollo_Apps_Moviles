package com.example.tasklink.data.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

data class StudentTask(
    val id: Long,
    val title: String,
    val description: String,
    val dueDate: String,
    val courseName: String,
    val grade: String,
    val sectionName: String,
    val schoolYear: Int,
    val submissionStatus: String? = null
)

data class SubmitStudentTaskRequest(val comment: String)

data class StudentTaskSubmissionReceipt(val status: String)

data class StudentSubmissionDetail(
    val comment: String,
    val submittedAt: String,
    val status: String,
    val attachmentName: String?,
    val grade: Int? = null,
    val feedback: String? = null
)

class StudentTaskAttachmentException(message: String) : Exception(message)

interface StudentTasksApi {
    @GET("student/tasks")
    suspend fun list(): List<StudentTask>

    @POST("student/tasks/{taskId}/submissions")
    suspend fun submit(
        @Path("taskId") taskId: Long,
        @Body request: SubmitStudentTaskRequest
    ): StudentTaskSubmissionReceipt

    @Multipart
    @POST("student/tasks/{taskId}/submissions")
    suspend fun submitWithAttachment(
        @Path("taskId") taskId: Long,
        @Part("comment") comment: RequestBody,
        @Part attachment: MultipartBody.Part
    ): StudentTaskSubmissionReceipt

    @GET("student/tasks/{taskId}/submission")
    suspend fun getSubmissionDetail(
        @Path("taskId") taskId: Long
    ): StudentSubmissionDetail
}

class StudentTasksRepository(
    private val api: StudentTasksApi,
    private val contentResolver: ContentResolver
) {
    suspend fun list(): List<StudentTask> = api.list()
    suspend fun getSubmissionDetail(taskId: Long): StudentSubmissionDetail =
        api.getSubmissionDetail(taskId)

    suspend fun submit(
        taskId: Long,
        comment: String,
        attachmentUri: Uri? = null
    ): StudentTaskSubmissionReceipt {
        val cleanComment = comment.trim()
        if (attachmentUri == null) {
            return api.submit(taskId, SubmitStudentTaskRequest(cleanComment))
        }

        return api.submitWithAttachment(
            taskId,
            cleanComment.toRequestBody("text/plain; charset=utf-8".toMediaType()),
            readAttachment(attachmentUri)
        )
    }

    private suspend fun readAttachment(uri: Uri): MultipartBody.Part =
        withContext(Dispatchers.IO) {
            try {
                val fileName = submissionFileName(contentResolver, uri)
                val contentType = contentResolver.getType(uri)?.toMediaTypeOrNull()
                    ?: "application/octet-stream".toMediaType()
                val stream = contentResolver.openInputStream(uri)
                    ?: throw StudentTaskAttachmentException("No se pudo abrir el archivo.")

                val output = ByteArrayOutputStream()
                stream.use { input ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var count = input.read(buffer)
                    while (count != -1) {
                        if (output.size() + count > MAX_ATTACHMENT_BYTES) {
                            throw StudentTaskAttachmentException("El archivo supera los 10 MB.")
                        }
                        output.write(buffer, 0, count)
                        count = input.read(buffer)
                    }
                }

                if (output.size() == 0) {
                    throw StudentTaskAttachmentException("El archivo está vacío.")
                }

                MultipartBody.Part.createFormData(
                    "attachment",
                    fileName,
                    output.toByteArray().toRequestBody(contentType)
                )
            } catch (_: IOException) {
                throw StudentTaskAttachmentException("No se pudo leer el archivo. Vuelve a seleccionarlo.")
            } catch (_: SecurityException) {
                throw StudentTaskAttachmentException("Vuelve a seleccionar el archivo para dar acceso a la app.")
            }
        }

    private companion object {
        const val MAX_ATTACHMENT_BYTES = 10 * 1024 * 1024
    }
}

internal fun submissionFileName(contentResolver: ContentResolver, uri: Uri): String {
    return contentResolver.query(
        uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }?.takeIf { it.isNotBlank() } ?: "adjunto"
}
