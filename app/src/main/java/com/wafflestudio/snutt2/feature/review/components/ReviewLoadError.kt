package com.wafflestudio.snutt2.feature.review.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.ui.components.compose.clicks
import com.wafflestudio.snutt2.ui.preview.SnuttPreview
import com.wafflestudio.snutt2.ui.preview.SnuttPreviewCenteredSurface
import com.wafflestudio.snutt2.ui.theme.SNUTTColors
import com.wafflestudio.snutt2.ui.theme.SNUTTTypography

/** 강의평 화면의 불러오기 실패 안내와 다시 시도 버튼. */
@Composable
fun ReviewLoadError(
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.review_load_failed), style = SNUTTTypography.body1.copy(color = SNUTTColors.TextAlternative))
        Text(
            text = stringResource(R.string.review_retry),
            style = SNUTTTypography.body1.copy(color = SNUTTColors.MainBlue),
            modifier = Modifier.clicks(onClick = onRetryClick).padding(4.dp),
        )
    }
}

@SnuttPreview
@Composable
private fun ReviewLoadError_Default() {
    SnuttPreviewCenteredSurface {
        ReviewLoadError(onRetryClick = {})
    }
}
