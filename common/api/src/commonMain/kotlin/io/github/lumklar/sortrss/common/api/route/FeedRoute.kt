package io.github.lumklar.sortrss.common.api.route

object FeedRoute {
    const val FEED_BASE = "/feed"
    const val FEED_FEVER = "$FEED_BASE/fever"
    const val FEED_GOOGLE = "$FEED_BASE/google"
    /** 凭系统凭证获取当前数据源的聚合信息（凭证放 X-Access-Key header）。 */
    const val FEED_BY_KEY = "$FEED_BASE/current"
}