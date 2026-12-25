package com.carlos.vivamaxia

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.random.Random

private val Fundo = Color(0xFF0B0714)
private val Cartao = Color(0xFF1A1230)
private val Roxo = Color(0xFF8B5CF6)
private val Rosa = Color(0xFFEC4899)
private val Texto = Color(0xFFF5F0FF)
private val TextoFraco = Color(0xFFB9A8D9)

private data class Preset(val rotulo: String, val ingles: String)

private val PRESETS = listOf(
    Preset("Foto real humana", "photorealistic real human woman, realistic skin texture, natural photo, detailed face"),
    Preset("Coreana 37-39", "South Korean woman, 37 to 39 years old"),
    Preset("Praia corpo todo", "at the beach, full body shot, beach outfit, sunny day"),
    Preset("Em casa pose de lado", "at home, side pose, indoor natural light"),
    Preset("Selfie 360p", "mirror selfie, low quality 360p phone camera photo, casual amateur photo"),
    Preset("Sorrindo", "smiling")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Rosa,
                    secondary = Roxo,
                    background = Fundo,
                    surface = Cartao,
                    onBackground = Texto,
                    onSurface = Texto
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Fundo) {
                    TelaPrincipal()
                }
            }
        }
    }
}

@Composable
private fun TelaPrincipal() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var referenciaUri by remember { mutableStateOf<Uri?>(null) }
    var selecionados by remember { mutableStateOf<Set<String>>(setOf("Foto real humana")) }
    var descricao by remember { mutableStateOf("") }
    var promptLivre by remember { mutableStateOf("") }
    var gerando by remember { mutableStateOf(false) }
    var esperaSegundos by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf<String?>(null) }
    var resultado by remember { mutableStateOf<Bitmap?>(null) }
    var arquivoResultado by remember { mutableStateOf<File?>(null) }
    var historico by remember { mutableStateOf<List<File>>(emptyList()) }

    val escolherImagem = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> referenciaUri = uri }

    fun salvarResultadoNaGaleria() {
        val arquivo = arquivoResultado ?: return
        scope.launch {
            val ok = withContext(Dispatchers.IO) { salvarNaGaleria(context, arquivo) }
            status = if (ok) {
                "Salva na galeria (álbum Vivamax IA)."
            } else {
                "Não consegui salvar na galeria."
            }
        }
    }

    // Android 8/9 (API 26-28) exige permissão para gravar na galeria.
    val pedirPermissaoGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedida ->
        if (concedida) {
            salvarResultadoNaGaleria()
        } else {
            status = "Permissão negada: não deu pra salvar na galeria."
        }
    }

    LaunchedEffect(Unit) {
        historico = listarHistorico(context)
    }

    LaunchedEffect(esperaSegundos) {
        if (esperaSegundos > 0) {
            delay(1000)
            esperaSegundos -= 1
        }
    }

    fun gerar() {
        if (gerando || esperaSegundos > 0) return
        gerando = true
        status = "Gerando imagem… pode levar alguns segundos."
        val promptFinal = montarPrompt(selecionados, descricao, promptLivre)
        scope.launch {
            val resposta = withContext(Dispatchers.IO) { baixarImagem(promptFinal) }
            gerando = false
            when {
                resposta.bytes != null -> {
                    val bitmap = BitmapFactory.decodeByteArray(resposta.bytes, 0, resposta.bytes.size)
                    if (bitmap == null) {
                        status = "A imagem veio inválida. Tenta de novo."
                    } else {
                        val arquivo = withContext(Dispatchers.IO) {
                            salvarNoHistorico(context, resposta.bytes)
                        }
                        resultado = bitmap
                        arquivoResultado = arquivo
                        historico = listarHistorico(context)
                        status = "Pronto! Salva no histórico do app."
                        esperaSegundos = 45
                    }
                }
                resposta.codigo == 402 || resposta.codigo == 429 -> {
                    status = "Limite grátis atingido: espera ~45s e tenta de novo."
                    esperaSegundos = 45
                }
                else -> {
                    status = resposta.erro ?: "Erro ao gerar (código ${resposta.codigo}). Confere a internet e tenta de novo."
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Vivamax IA", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Texto)
        Text(
            "Transforma desenho em versão foto real humana",
            fontSize = 14.sp,
            color = TextoFraco
        )
        Spacer(Modifier.height(10.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Cartao),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Geração grátis via Pollinations: 1 imagem por vez, a cada ~45 segundos. " +
                    "É texto→imagem, então a fidelidade ao desenho é limitada — descreve bem a roupa, " +
                    "o cabelo e a pose no campo abaixo pra chegar mais perto do original.",
                fontSize = 13.sp,
                color = TextoFraco,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        Text("1. Desenho de referência", fontWeight = FontWeight.Bold, color = Texto)
        Spacer(Modifier.height(8.dp))
        if (referenciaUri != null) {
            AsyncImage(
                model = referenciaUri,
                contentDescription = "Desenho de referência",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.height(8.dp))
        }
        OutlinedButton(
            onClick = { escolherImagem.launch("image/*") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (referenciaUri == null) "Escolher desenho da galeria" else "Trocar desenho")
        }

        Spacer(Modifier.height(16.dp))
        Text("2. Estilo da transformação", fontWeight = FontWeight.Bold, color = Texto)
        Spacer(Modifier.height(8.dp))
        PRESETS.chunked(2).forEach { linha ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                linha.forEach { preset ->
                    val ativo = preset.rotulo in selecionados
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (ativo) Rosa else Cartao)
                            .border(1.dp, if (ativo) Rosa else Roxo, RoundedCornerShape(12.dp))
                            .clickable {
                                selecionados = if (ativo) {
                                    selecionados - preset.rotulo
                                } else {
                                    selecionados + preset.rotulo
                                }
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            preset.rotulo,
                            color = Texto,
                            fontSize = 14.sp,
                            fontWeight = if (ativo) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                if (linha.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(8.dp))
        Text("3. Descreve o desenho (pra fidelidade)", fontWeight = FontWeight.Bold, color = Texto)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = descricao,
            onValueChange = { descricao = it },
            label = { Text("Roupa, cabelo, pose…") },
            placeholder = { Text("Ex.: cabelo curto preto, terno azul-marinho, segurando celular") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = promptLivre,
            onValueChange = { promptLivre = it },
            label = { Text("Prompt livre (opcional)") },
            placeholder = { Text("Qualquer detalhe extra que tu quiser") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { gerar() },
            enabled = !gerando && esperaSegundos == 0,
            colors = ButtonDefaults.buttonColors(containerColor = Rosa),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            when {
                gerando -> {
                    CircularProgressIndicator(
                        color = Texto,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Gerando…", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                esperaSegundos > 0 -> Text(
                    "Espera ${esperaSegundos}s (limite grátis)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                else -> Text("Gerar imagem", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (status != null) {
            Spacer(Modifier.height(10.dp))
            Text(status!!, fontSize = 14.sp, color = TextoFraco)
        }

        if (resultado != null) {
            Spacer(Modifier.height(16.dp))
            Text("Resultado", fontWeight = FontWeight.Bold, color = Texto)
            Spacer(Modifier.height(8.dp))
            Image(
                bitmap = resultado!!.asImageBitmap(),
                contentDescription = "Imagem gerada",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val precisaPermissao =
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                                ) != PackageManager.PERMISSION_GRANTED
                        if (precisaPermissao) {
                            pedirPermissaoGaleria.launch(
                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                            )
                        } else {
                            salvarResultadoNaGaleria()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Roxo),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Salvar na galeria")
                }
                OutlinedButton(
                    onClick = {
                        arquivoResultado?.let { compartilhar(context, it) }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Compartilhar")
                }
            }
        }

        if (historico.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("Histórico", fontWeight = FontWeight.Bold, color = Texto)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(historico) { arquivo ->
                    AsyncImage(
                        model = arquivo,
                        contentDescription = "Imagem do histórico",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 90.dp, height = 120.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val bitmap = BitmapFactory.decodeFile(arquivo.absolutePath)
                                if (bitmap != null) {
                                    resultado = bitmap
                                    arquivoResultado = arquivo
                                    status = null
                                }
                            }
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Vivamax IA • imagens geradas por IA (Pollinations). Confira o resultado antes de compartilhar.",
            fontSize = 12.sp,
            color = TextoFraco
        )
    }
}

private fun montarPrompt(
    selecionados: Set<String>,
    descricao: String,
    promptLivre: String
): String {
    val partes = mutableListOf<String>()
    PRESETS.filter { it.rotulo in selecionados }.forEach { partes.add(it.ingles) }
    if (partes.isEmpty()) {
        partes.add("photorealistic real human woman, realistic skin texture, natural photo")
    }
    if (descricao.isNotBlank()) partes.add(descricao.trim())
    if (promptLivre.isNotBlank()) partes.add(promptLivre.trim())
    return partes.joinToString(", ")
}

private data class RespostaImagem(
    val bytes: ByteArray?,
    val codigo: Int,
    val erro: String? = null
)

private fun baixarImagem(prompt: String): RespostaImagem {
    return try {
        val codificado = URLEncoder.encode(prompt, "UTF-8").replace("+", "%20")
        val seed = Random.nextInt(1, 1_000_000)
        val url = URL(
            "https://image.pollinations.ai/prompt/$codificado" +
                "?width=768&height=1024&seed=$seed&nologo=true"
        )
        val conexao = url.openConnection() as HttpURLConnection
        conexao.connectTimeout = 30_000
        conexao.readTimeout = 120_000
        conexao.requestMethod = "GET"
        val codigo = conexao.responseCode
        if (codigo == HttpURLConnection.HTTP_OK) {
            val bytes = conexao.inputStream.use { it.readBytes() }
            RespostaImagem(bytes = bytes, codigo = codigo)
        } else {
            RespostaImagem(bytes = null, codigo = codigo)
        }
    } catch (e: Exception) {
        RespostaImagem(
            bytes = null,
            codigo = -1,
            erro = "Sem conexão ou tempo esgotado. Confere a internet e tenta de novo."
        )
    }
}

private fun pastaHistorico(context: Context): File {
    val pasta = File(context.filesDir, "history")
    if (!pasta.exists()) pasta.mkdirs()
    return pasta
}

private fun listarHistorico(context: Context): List<File> {
    return pastaHistorico(context)
        .listFiles { arquivo -> arquivo.extension.equals("jpg", ignoreCase = true) }
        ?.sortedByDescending { it.lastModified() }
        ?: emptyList()
}

private fun salvarNoHistorico(context: Context, bytes: ByteArray): File {
    val arquivo = File(pastaHistorico(context), "vivamax-${System.currentTimeMillis()}.jpg")
    arquivo.writeBytes(bytes)
    return arquivo
}

private fun salvarNaGaleria(context: Context, arquivo: File): Boolean {
    return try {
        val valores = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, arquivo.name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Vivamax IA")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            valores
        ) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { saida ->
            arquivo.inputStream().use { entrada -> entrada.copyTo(saida) }
        } ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            valores.clear()
            valores.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, valores, null, null)
        }
        true
    } catch (e: Exception) {
        false
    }
}

private fun compartilhar(context: Context, arquivo: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "com.carlos.vivamaxia.fileprovider",
        arquivo
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Compartilhar imagem"))
}
