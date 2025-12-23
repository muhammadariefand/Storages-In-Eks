package com.example.notesfileapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.notesfileapp.ui.NotesViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NotesScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(vm: NotesViewModel = viewModel()) {
    val ctx = LocalContext.current
    val resolver = ctx.contentResolver

    // Mengambil state dari ViewModel
    val fileName by vm.fileName.collectAsState()
    val content by vm.content.collectAsState()
    val target by vm.target.collectAsState()
    val lastUri by vm.lastExternalUri.collectAsState()

    // --- SAF LAUNCHERS ---
    // Launcher untuk MEMBUAT file baru
    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let {
            // Ambil permission permanen agar bisa diakses lagi nanti [cite: 245]
            try {
                ctx.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (e: Exception) { }

            vm.setExternalUri(it)
            vm.saveExternal(resolver)
            Toast.makeText(ctx, "File SAF dibuat & disimpan.", Toast.LENGTH_SHORT).show()
        }
    }

    // Launcher untuk MEMBUKA file yang ada
    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                ctx.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (e: Exception) { }

            vm.setExternalUri(it)
            vm.openExternal(resolver)
            Toast.makeText(ctx, "File SAF dibuka.", Toast.LENGTH_SHORT).show()
        }
    }

    // LAYOUT UI
    Column(
        modifier = Modifier.padding(16.dp).fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Aplikasi Catatan (Internal & SAF)", style = MaterialTheme.typography.titleMedium)

        // Input Nama File
        OutlinedTextField(
            value = fileName,
            onValueChange = vm::setFileName,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nama file (mis: catat.txt)") }
        )

        // Input Isi Catatan
        OutlinedTextField(
            value = content,
            onValueChange = vm::setContent,
            modifier = Modifier.fillMaxWidth().height(160.dp),
            label = { Text("Isi Catatan") }
        )

        // Pilihan Target Penyimpanan (Chips)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Simpan ke:")
            FilterChip(
                selected = target == NotesViewModel.Target.INTERNAL,
                onClick = { vm.setTarget(NotesViewModel.Target.INTERNAL) },
                label = { Text("Internal") }
            )
            FilterChip(
                selected = target == NotesViewModel.Target.EXTERNAL_SAF,
                onClick = { vm.setTarget(NotesViewModel.Target.EXTERNAL_SAF) },
                label = { Text("Eksternal (SAF)") }
            )
        }

        // Tombol Aksi
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Tombol SIMPAN
            Button(onClick = {
                when (target) {
                    NotesViewModel.Target.INTERNAL -> {
                        vm.saveInternal()
                        Toast.makeText(ctx, "Disimpan di Internal", Toast.LENGTH_SHORT).show()
                    }
                    NotesViewModel.Target.EXTERNAL_SAF -> {
                        if (lastUri != null) {
                            // Jika sudah ada URI, langsung update
                            vm.saveExternal(resolver)
                            Toast.makeText(ctx, "Update file SAF sukses", Toast.LENGTH_SHORT).show()
                        } else {
                            // Jika belum ada, buka dialog Create Document
                            val suggestedName = if (fileName.isNotBlank()) fileName else "catatan.txt"
                            createDocLauncher.launch(suggestedName)
                        }
                    }
                }
            }) { Text("Simpan") }

            // Tombol BUKA
            OutlinedButton(onClick = {
                when (target) {
                    NotesViewModel.Target.INTERNAL -> {
                        vm.openInternal()
                        Toast.makeText(ctx, "Dibuka dari Internal", Toast.LENGTH_SHORT).show()
                    }
                    NotesViewModel.Target.EXTERNAL_SAF -> {
                        // Selalu buka picker untuk memilih file
                        openDocLauncher.launch(arrayOf("text/plain"))
                    }
                }
            }) { Text("Buka") }

            // Tombol HAPUS
            OutlinedButton(onClick = {
                when (target) {
                    NotesViewModel.Target.INTERNAL -> {
                        vm.deleteInternal()
                        Toast.makeText(ctx, "Dihapus dari Internal", Toast.LENGTH_SHORT).show()
                    }
                    NotesViewModel.Target.EXTERNAL_SAF -> {
                        if (lastUri != null) {
                            vm.deleteExternal(resolver)
                            Toast.makeText(ctx, "File SAF dihapus", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(ctx, "Pilih file dulu", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }) { Text("Hapus") }
        }

        // Log URI Terakhir (untuk debug/info)
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn {
            item {
                Text(
                    text = "Uri SAF Terakhir: ${lastUri ?: "(Belum dipilih)"}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}