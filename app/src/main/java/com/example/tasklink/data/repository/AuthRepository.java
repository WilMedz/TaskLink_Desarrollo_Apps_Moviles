package com.example.tasklink.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;

import com.example.tasklink.TaskLinkApp;
import com.example.tasklink.data.local.SecureStorage;
import com.example.tasklink.data.model.AccessResponse;
import com.example.tasklink.data.model.LoginResponse;
import com.example.tasklink.util.AppRole;
import com.example.tasklink.util.Constants;
import com.example.tasklink.util.Resource;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Header;
import android.util.Log;
public class AuthRepository {

    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    private final SecureStorage storage =
            TaskLinkApp.get().storage();

    private final AccessApi accessApi;

    public AuthRepository() {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();

        accessApi = new Retrofit.Builder()
                .baseUrl(Constants.BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(AccessApi.class);
    }

    public void login(

            String usuario,
            String clave,
            MutableLiveData<Resource<LoginResponse>> out
    ) {
        String email = usuario == null ? "" : usuario.trim();

        if (email.isEmpty() || clave == null || clave.isEmpty()) {
            out.setValue(
                    Resource.error("Ingresa tu correo y contraseña.")
            );
            return;
        }

        storage.clear();
        auth.signOut();

        out.setValue(Resource.loading());

        auth.signInWithEmailAndPassword(email, clave)
                .addOnCompleteListener(signInTask -> {
                    if (!signInTask.isSuccessful()) {
                        Exception error = signInTask.getException();

                        String message =
                                "No se pudo iniciar sesión en Firebase. " +
                                        "Comprueba tu conexión.";

                        if (
                                error instanceof
                                        FirebaseAuthInvalidCredentialsException
                                        || error instanceof
                                        FirebaseAuthInvalidUserException
                        ) {
                            message = "Correo o contraseña incorrectos.";
                        }

                        fail(out, message);
                        return;
                    }

                    FirebaseUser user = auth.getCurrentUser();

                    if (user == null) {
                        fail(out, "No se pudo obtener la cuenta.");
                        return;
                    }

                    if (!user.isEmailVerified()) {
                        user.sendEmailVerification()
                                .addOnCompleteListener(verificationTask -> {
                                    if (verificationTask.isSuccessful()) {
                                        fail(
                                                out,
                                                "Te enviamos un correo de " +
                                                        "verificación. Abre el enlace " +
                                                        "y vuelve a iniciar sesión."
                                        );
                                    } else {
                                        fail(
                                                out,
                                                "No se pudo enviar la " +
                                                        "verificación. Espera unos " +
                                                        "minutos e inténtalo nuevamente."
                                        );
                                    }
                                });

                        return;
                    }

                    user.getIdToken(true)
                            .addOnCompleteListener(tokenTask -> {
                                if (
                                        !tokenTask.isSuccessful()
                                                || tokenTask.getResult() == null
                                ) {
                                    fail(
                                            out,
                                            "No se pudo obtener el token Firebase."
                                    );
                                    return;
                                }

                                String token =
                                        tokenTask.getResult().getToken();

                                if (
                                        token == null
                                                || token.trim().isEmpty()
                                ) {
                                    fail(
                                            out,
                                            "Firebase devolvió un token vacío."
                                    );
                                    return;
                                }

                                requestAccess(user, token, out);
                            });
                });
    }

    private void requestAccess(
            FirebaseUser user,
            String token,
            MutableLiveData<Resource<LoginResponse>> out
    ) {
        accessApi.access("Bearer " + token)
                .enqueue(new Callback<AccessResponse>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<AccessResponse> call,
                            @NonNull Response<AccessResponse> response
                    ) {
                        if (!response.isSuccessful()) {
                            String message;

                            if (response.code() == 401) {
                                message =
                                        "El backend rechazó la autenticación.";
                            } else if (response.code() == 403) {
                                message =
                                        "El backend no autorizó el acceso. " +
                                                "Comprueba la asignación del UID " +
                                                "y la verificación del correo.";
                            } else {
                                message =
                                        "El backend no pudo confirmar el acceso.";
                            }

                            fail(out, message);
                            return;
                        }

                        AccessResponse access = response.body();
                        FirebaseUser currentUser = auth.getCurrentUser();

                        if (
                                access == null
                                        || access.uid == null
                                        || !user.getUid().equals(access.uid)
                                        || currentUser == null
                                        || !user.getUid().equals(currentUser.getUid())
                                        || !Boolean.TRUE.equals(access.emailVerified)
                                        || AppRole.fromValue(access.rol) == null
                        ) {
                            fail(
                                    out,
                                    "La respuesta de acceso no es válida."
                            );
                            return;
                        }

                        LoginResponse session = new LoginResponse();

                        session.token = token;
                        session.rol = access.rol;
                        session.firebaseUid = access.uid;
                        session.nombres = user.getDisplayName();
                        session.apellidos = "";

                        storage.saveSession(session);
                        out.postValue(Resource.success(session));
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<AccessResponse> call,
                            @NonNull Throwable error
                    ) {
                        fail(
                                out,
                                "No se pudo conectar con el servidor. Inténtalo nuevamente."
                        );
                    }
                });
    }

    private void fail(
            MutableLiveData<Resource<LoginResponse>> out,
            String message
    ) {
        storage.clear();
        auth.signOut();

        out.postValue(Resource.error(message));
    }

    public interface AccessApi {

        @GET("access")
        Call<AccessResponse> access(
                @Header("Authorization") String authorization
        );
    }
}