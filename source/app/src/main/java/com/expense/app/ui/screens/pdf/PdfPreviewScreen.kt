package com.expense.app.ui.screens.pdf

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expense.app.di.AppContainer
import com.expense.app.pdf.PdfFiles
import com.expense.app.pdf.PdfPreviewRenderer
import com.expense.app.ui.components.EmptyState
import com.expense.app.ui.components.ExpenseTopBar
import com.expense.app.ui.components.LoadingState
import com.expense.app.ui.theme.Background
import com.expense.app.ui.theme.DarkBlue
import com.expense.app.ui.theme.OutlineVariantWarm
import com.expense.app.ui.theme.PrimaryBlue
import com.expense.app.ui.theme.SurfaceWhite
import com.expense.app.ui.theme.TextPrimary
import com.expense.app.ui.theme.TextSecondary
import com.expense.app.ui.viewmodel.ExpenseViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PdfPreviewScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val viewModel: PdfPreviewViewModel = viewModel(
        factory = remember(container) {
            ExpenseViewModelFactory { handle ->
                PdfPreviewViewModel(
                    context = container.appContext,
                    savedStateHandle = handle,
                    expenseRepository = container.expenseRepository,
                    pdfReportGenerator = container.pdfReportGenerator,
                    preferences = container.preferences,
                    messenger = container.messenger,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) viewModel.saveTo(uri)
    }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ExpenseTopBar(
                title = "PDF report",
                onBack = onBack,
            )
        },
        bottomBar = {
            if (state is PdfPreviewUiState.Ready) {
                val bytes = (state as PdfPreviewUiState.Ready).bytes
                Surface(color = Background, shadowElevation = 0.dp) {
                    Row(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    try {
                                        val file = withContext(Dispatchers.IO) {
                                            PdfFiles.writeToCache(context, bytes, viewModel.month)
                                        }
                                        context.startActivity(PdfFiles.shareIntent(context, file))
                                    } catch (_: ActivityNotFoundException) {
                                        container.messenger.error(
                                            "No app is available to share this PDF.",
                                        )
                                    } catch (_: Exception) {
                                        container.messenger.error(
                                            "Couldn't prepare the PDF for sharing.",
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, OutlineVariantWarm),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = DarkBlue,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Share", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { saveLauncher.launch(viewModel.fileName()) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkBlue,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SaveAlt,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Save", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        },
    ) { padding ->
        when (val current = state) {
            PdfPreviewUiState.Loading -> {
                LoadingState(
                    message = "Creating your PDF report…",
                    modifier = Modifier.padding(padding),
                )
            }

            is PdfPreviewUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Outlined.ErrorOutline,
                        title = "Report unavailable",
                        message = current.message,
                        actionLabel = "Try again",
                        onAction = viewModel::retry,
                    )
                }
            }

            is PdfPreviewUiState.Ready -> {
                PdfPages(
                    bytes = current.bytes,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                )
            }
        }
    }
}

@Composable
private fun PdfPages(bytes: ByteArray, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val rendererHolder = remember { mutableStateOf<PdfPreviewRenderer?>(null) }
    var openError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(bytes) {
        openError = null
        try {
            rendererHolder.value?.close()
            rendererHolder.value = PdfPreviewRenderer.open(context, bytes)
        } catch (_: Exception) {
            openError = "The PDF couldn't be displayed. You can still save or share it."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            rendererHolder.value?.close()
            rendererHolder.value = null
        }
    }

    val renderer = rendererHolder.value
    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(LocalDensity.current) {
            (maxWidth - 40.dp).toPx().toInt().coerceAtLeast(400)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = renderer?.let {
                            if (it.pageCount == 1) "1 page" else "${it.pageCount} pages"
                        } ?: "Preparing preview…",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "A4 · ready to print",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            if (openError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, OutlineVariantWarm),
                    ) {
                        Text(
                            text = openError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else if (renderer == null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryBlue,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            } else {
                items(
                    count = renderer.pageCount,
                    key = { index -> "page-$index" },
                ) { index ->
                    PdfPage(
                        renderer = renderer,
                        pageIndex = index,
                        widthPx = widthPx,
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfPage(
    renderer: PdfPreviewRenderer,
    pageIndex: Int,
    widthPx: Int,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, renderer, pageIndex, widthPx) {
        value = try {
            withContext(Dispatchers.IO) {
                renderer.renderPage(pageIndex, widthPx)
            }
        } catch (_: Exception) {
            null
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, OutlineVariantWarm),
            shadowElevation = 2.dp,
        ) {
            val page = bitmap
            if (page != null) {
                Image(
                    bitmap = page.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = PrimaryBlue,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Page ${pageIndex + 1}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
