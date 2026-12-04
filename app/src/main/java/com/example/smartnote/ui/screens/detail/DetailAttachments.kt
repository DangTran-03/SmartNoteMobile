package com.example.smartnote.ui.screens.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.smartnote.data.local.entity.AttachmentEntity
import java.io.File

@Composable
fun AttachmentGallery(
    items: List<AttachmentEntity>,
    fileOf: (AttachmentEntity) -> File,
    modifier: Modifier = Modifier
) {
    var viewerIndex by remember { mutableStateOf<Int?>(null) }

    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(items, key = { _, a -> a.id }) { index, a ->
            AsyncImage(
                model = fileOf(a),
                contentDescription = "Ảnh đính kèm",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { viewerIndex = index }
            )
        }
    }

    viewerIndex?.let { start ->
        if (start in items.indices) {
            ImageViewer(items, fileOf, start, onClose = { viewerIndex = null })
        } else {
            viewerIndex = null
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ImageViewer(
    items: List<AttachmentEntity>,
    fileOf: (AttachmentEntity) -> File,
    startIndex: Int,
    onClose: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = startIndex) { items.size }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onClose)
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                AsyncImage(
                    model = fileOf(items[page]),
                    contentDescription = "Ảnh ${page + 1}/${items.size}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                "${pagerState.currentPage + 1}/${items.size}  ·  Chạm để đóng",
                color = Color.White,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp)
            )
        }
    }
}