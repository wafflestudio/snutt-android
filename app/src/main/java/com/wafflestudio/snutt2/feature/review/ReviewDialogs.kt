package com.wafflestudio.snutt2.feature.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.ui.components.compose.ConfirmDialog
import com.wafflestudio.snutt2.ui.components.compose.CustomDialog
import com.wafflestudio.snutt2.ui.components.compose.clicks
import com.wafflestudio.snutt2.ui.preview.ReviewPreviewData
import com.wafflestudio.snutt2.ui.preview.SnuttPreview
import com.wafflestudio.snutt2.ui.preview.SnuttPreviewSurface
import com.wafflestudio.snutt2.ui.theme.SNUTTColors
import com.wafflestudio.snutt2.ui.theme.SNUTTTypography

/** 더보기(⋮)를 누른 강의평. 수정 화면으로 가려면 강좌 ID 도 필요하다. */
data class ReviewMenuTarget(
    val courseId: CourseId,
    val review: Review,
)

/** 강의평 더보기(⋮)에서 이어지는 다이얼로그. 본인 강의평은 수정·삭제, 남의 강의평은 신고. */
sealed interface ReviewDialogState {
    data object None : ReviewDialogState
    data class Menu(val target: ReviewMenuTarget) : ReviewDialogState
    data class ConfirmDelete(val target: ReviewMenuTarget) : ReviewDialogState
    data class Report(val target: ReviewMenuTarget, val content: String = "") : ReviewDialogState {
        val canSubmit: Boolean get() = content.isNotBlank()
    }

    /** 메뉴 → 삭제 확인. 메뉴가 아니면 그대로. */
    fun toConfirmDelete(): ReviewDialogState = (this as? Menu)?.let { ConfirmDelete(it.target) } ?: this

    /** 메뉴 → 신고 입력. 메뉴가 아니면 그대로. */
    fun toReport(): ReviewDialogState = (this as? Menu)?.let { Report(it.target) } ?: this

    fun withReportContent(content: String): ReviewDialogState = (this as? Report)?.copy(content = content) ?: this
}

@Composable
fun ReviewDialogs(
    state: ReviewDialogState,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onReportClick: () -> Unit,
    onConfirmDelete: () -> Unit,
    onReportContentChange: (String) -> Unit,
    onSubmitReport: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (state) {
        ReviewDialogState.None -> Unit
        is ReviewDialogState.Menu -> CustomDialog(
            onDismiss = onDismiss,
            onConfirm = {},
            positiveButtonText = null,
            negativeButtonText = null,
        ) {
            Column {
                if (state.target.review.isMine) {
                    ReviewMenuItem(stringResource(R.string.review_menu_edit), onEditClick)
                    ReviewMenuItem(stringResource(R.string.review_menu_delete), onDeleteClick)
                } else {
                    ReviewMenuItem(stringResource(R.string.review_menu_report), onReportClick)
                }
            }
        }
        is ReviewDialogState.ConfirmDelete -> ConfirmDialog(
            onDismiss = onDismiss,
            onConfirm = onConfirmDelete,
            title = stringResource(R.string.review_delete_confirm),
            positiveButtonText = stringResource(R.string.review_menu_delete),
        )
        // 사유가 비어 있으면 신고 버튼을 비활성으로 보여야 해서 CustomDialog 의 기본 버튼 대신 직접 그린다.
        is ReviewDialogState.Report -> CustomDialog(
            onDismiss = onDismiss,
            onConfirm = {},
            title = stringResource(R.string.review_report_title),
            positiveButtonText = null,
            negativeButtonText = null,
        ) {
            Column {
                OutlinedTextField(
                    value = state.content,
                    onValueChange = onReportContentChange,
                    placeholder = { Text(stringResource(R.string.review_report_placeholder), style = SNUTTTypography.body2) },
                    textStyle = SNUTTTypography.body1,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(30.dp, Alignment.End),
                ) {
                    Text(
                        text = stringResource(R.string.common_cancel),
                        style = SNUTTTypography.body1,
                        modifier = Modifier.clicks(onClick = onDismiss),
                    )
                    Text(
                        text = stringResource(R.string.review_menu_report),
                        style = SNUTTTypography.body1.copy(color = if (state.canSubmit) SNUTTColors.Black900 else SNUTTColors.TextAssistive),
                        modifier = Modifier.clicks { if (state.canSubmit) onSubmitReport() },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewMenuItem(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = SNUTTTypography.body1.copy(color = SNUTTColors.Black900),
        modifier = Modifier.fillMaxWidth().clicks(onClick = onClick).padding(vertical = 14.dp),
    )
}

@SnuttPreview
@Composable
private fun ReviewDialogs_MyMenu() {
    SnuttPreviewSurface {
        ReviewDialogs(
            state = ReviewDialogState.Menu(
                ReviewMenuTarget(ReviewPreviewData.course.id, ReviewPreviewData.reviews.first().copy(isMine = true)),
            ),
            onEditClick = {},
            onDeleteClick = {},
            onReportClick = {},
            onConfirmDelete = {},
            onReportContentChange = {},
            onSubmitReport = {},
            onDismiss = {},
        )
    }
}
