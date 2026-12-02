package io.github.lumklar.sortrss.server.infrastructure.config.domain

import io.github.lumklar.sortrss.common.domain.model.user.PasswordPolicy
import io.github.lumklar.sortrss.common.domain.model.user.StandardPasswordPolicy
import io.github.lumklar.sortrss.common.business.digest.DefaultDigestSchedulePolicy
import io.github.lumklar.sortrss.common.business.digest.DigestSchedulePolicy
import io.github.lumklar.sortrss.common.business.fingerprint.DefaultArticleFingerprintStrategy
import io.github.lumklar.sortrss.common.business.keyword.DefaultArticleKeywordExtractor
import io.github.lumklar.sortrss.common.business.ranking.KeywordRankingStrategy
import io.github.lumklar.sortrss.common.business.sync.DataSourceSyncSchedulePolicy
import io.github.lumklar.sortrss.common.business.sync.DefaultDataSourceSyncSchedulePolicy
import io.github.lumklar.sortrss.common.domain.shared.ability.AccessKeyGenerator
import io.github.lumklar.sortrss.common.domain.shared.ability.PasswordEncoder
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleFingerprintStrategy
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleKeywordExtractor
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleRankingStrategy
import io.github.lumklar.sortrss.common.domain.shared.ability.datasource.FeedServiceFactory
import io.github.lumklar.sortrss.common.foundation.shared.ability.datasource.DefaultFeedServiceFactory
import io.github.lumklar.sortrss.server.infrastructure.security.BCryptPasswordEncoder
import io.github.lumklar.sortrss.server.infrastructure.security.SecureRandomAccessKeyGenerator
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class DomainAbilityBeanConfig {
    @Bean
    fun passwordEncoder(): PasswordEncoder {
        return BCryptPasswordEncoder()
    }

    @Bean
    fun passwordPolicy(): PasswordPolicy {
        return StandardPasswordPolicy()
    }

    @Bean
    fun feedServiceFactory(): FeedServiceFactory {
        return DefaultFeedServiceFactory()
    }

    @Bean
    fun accessKeyGenerator(): AccessKeyGenerator {
        return SecureRandomAccessKeyGenerator()
    }

    @Bean
    fun articleFingerprintStrategy(): ArticleFingerprintStrategy {
        return DefaultArticleFingerprintStrategy()
    }

    @Bean
    fun articleKeywordExtractor(): ArticleKeywordExtractor {
        return DefaultArticleKeywordExtractor()
    }

    @Bean
    fun dataSourceSyncSchedulePolicy(): DataSourceSyncSchedulePolicy {
        return DefaultDataSourceSyncSchedulePolicy()
    }

    /** 默认关键词排序；未来 AI 排序实现替换此 Bean 即可，用例签名不变（D5）。 */
    @Bean
    fun articleRankingStrategy(): ArticleRankingStrategy {
        return KeywordRankingStrategy()
    }

    @Bean
    fun digestSchedulePolicy(): DigestSchedulePolicy {
        return DefaultDigestSchedulePolicy()
    }
}
