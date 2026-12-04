package com.example.tasklink.data.repository

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.nio.file.Files
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Streaming

data class TeacherTaskSubmission(
    val id: Long,
    val studentName: String,
    val comment: String,
    val submittedAt: String,
    val status: String,
    val attachmentName: String?,
    val grade: Int?,
    val feedback: String?
)

data class TeacherGrade(val grade: Int, val feedback: String)

data class ReviewAttachment(val uri: Uri, val mimeType: String)

interface TeacherTaskSubmissionsApi {
    @GET("teacher/tasks/{taskId}/submissions")
    suspend fun list(@Path("taskId") taskId: Long): List<TeacherTaskSubmission>

    @Streaming
    @GET("teacher/tasks/{taskId}/submissions/{submissionId}/attachment")
    suspend fun download(
        @Path("taskId") taskId: Long,
        @Path("submissionId") submissionId: Long
    ): ResponseBody

    @PUT("teacher/tasks/{taskId}/submissions/{submissionId}/grade")
    suspend fun grade(
        @Path("taskId") taskId: Long,
        @Path("submissionId") submissionId: Long,
        @Body grade: TeacherGrade
    ): TeacherGrade
}

class TeacherTaskSubmissionsRepository(
    private val api: TeacherTaskSubmissionsApi,
    private val context: Context
) {
    suspend fun list(taskId: Long): List<TeacherTaskSubmission> = api.list(taskId)

    suspend fun grade(taskId: Long, submissionId: Long, grade: TeacherGrade): TeacherGrade =
        api.grade(taskId, submissionId, grade)

    suspend fun download(taskId: Long, submissionId: Long, attachmentName: String): ReviewAttachment =
        withContext(Dispatchers.IO) {
            val cache = File(context.cacheDir, "teacher-attachments")
            Files.createDirectories(cache.toPath())
            val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
            cache.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }

            val extension = attachmentName.substringAfterLast('.', "")
                .lowercase(Locale.ROOT)
                .takeIf { it.matches(Regex("[a-z0-9]{1,10}")) }
            val mimeType = extension?.let(MimeTypeMap.getSingleton()::getMimeTypeFromExtension)
                ?: "application/octet-stream"
            val suffix = extension?.let { ".$it" } ?: ".bin"
            val file = File.createTempFile("entrega-", suffix, cache)
            try {
                api.download(taskId, submissionId).use { body ->
                    file.outputStream().use { output -> body.byteStream().copyTo(output) }
                }
                ReviewAttachment(
                    FileProvider.getUriForFile(context, "${context.packageName}.teacher-attachments", file),
                    mimeType
                )
            } catch (error: Exception) {
                file.delete()
                throw error
            }
        }
}
