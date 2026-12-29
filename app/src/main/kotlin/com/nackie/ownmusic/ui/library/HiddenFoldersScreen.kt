package com.nackie.ownmusic.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nackie.ownmusic.R
import com.nackie.ownmusic.ui.components.ScreenHeader
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HiddenFoldersScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val folders = library?.hiddenFolders ?: return
    Column(modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.more_hidden_folders), onBack = onBack)
        if (folders.isEmpty()) {
            Text(
                text = stringResource(R.string.hidden_folders_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(folders, key = { it.path }) { folder ->
                HiddenFolderRow(folder, onShow = { viewModel.showFolder(folder.path) })
            }
        }
    }
}
