package com.wafflestudio.snutt2.feature.review

import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.review.ReviewRepository
import com.wafflestudio.snutt2.domain.model.review.Review

/** 화면에 보이는 좋아요 상태를 뒤집는다. [review] 는 좋아요 오버레이가 적용된 값이어야 한다. */
suspend fun ReviewRepository.toggleLike(review: Review): Result<Unit> = if (review.isLiked) unlikeReview(review.id) else likeReview(review.id)
