package com.example.lab6;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.squareup.picasso.Picasso;


public class PerfilFragment extends Fragment {

    private ImageView imgPerfil;
    private TextView txtNombre, txtCorreo, txtDni;
    private Button btnCambiarFoto;

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private CloudStorage cloudStorage;

    private static final int PICK_IMAGE = 101;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_perfil, container, false);

        imgPerfil = v.findViewById(R.id.imgPerfil);
        txtNombre = v.findViewById(R.id.txtNombre);
        txtCorreo = v.findViewById(R.id.txtCorreo);
        txtDni = v.findViewById(R.id.txtDni);
        btnCambiarFoto = v.findViewById(R.id.btnCambiarFoto);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        cloudStorage = new CloudStorage();

        cargarDatosUsuario();

        btnCambiarFoto.setOnClickListener(x -> abrirGaleria());

        return v;
    }

    private void cargarDatosUsuario() {
        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();

        db.collection("usuarios").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String nombre = doc.getString("nombre");
                        String correo = doc.getString("correo");
                        String dni = doc.getString("dni");
                        String url = doc.getString("fotoUrl");

                        if (nombre != null) {
                            txtNombre.setText("Nombre: " + nombre);
                        }
                        // si no hay en Firestore usamos el del Auth como backup
                        if (correo == null || correo.isEmpty()) {
                            correo = auth.getCurrentUser().getEmail();
                        }
                        if (correo != null) {
                            txtCorreo.setText("Correo: " + correo);
                        }
                        if (dni != null) {
                            txtDni.setText("DNI: " + dni);
                        }

                        if (url != null && !url.isEmpty()) {
                            Picasso.get().load(url).into(imgPerfil);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(),
                                "Error cargando usuario: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    private void abrirGaleria() {
        Intent i = new Intent(Intent.ACTION_PICK);
        i.setType("image/*");
        startActivityForResult(i, PICK_IMAGE);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode,
                                 @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                subirImagen(uri);
            }
        }
    }

    private void subirImagen(Uri uri) {
        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();

        cloudStorage.subirImagen(uid, uri)
                .addOnSuccessListener(downloadUri -> {

                    String url = downloadUri.toString();

                    db.collection("usuarios").document(uid)
                            .update("fotoUrl", url);

                    // Mostrar en pantalla
                    Picasso.get().load(url).into(imgPerfil);

                    // Toast con el link (requisito del lab)
                    Toast.makeText(getContext(),
                            "Imagen subida: " + url,
                            Toast.LENGTH_LONG).show();

                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(),
                                "Error: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }
}