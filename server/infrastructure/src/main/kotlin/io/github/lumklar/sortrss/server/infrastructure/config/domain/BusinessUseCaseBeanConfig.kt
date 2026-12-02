package io.github.lumklar.sortrss.server.infrastructure.config.domain

import io.github.lumklar.sortrss.common.business.digest.DigestSchedulePolicy
import io.github.lumklar.sortrss.common.business.digest.GenerateDigestUseCase
import io.github.lumklar.sortrss.common.business.reading.RecordReadingEventUseCase
import io.github.lumklar.sortrss.common.business.sync.DataSourceSyncSchedulePolicy
import io.github.lumklar.sortrss.common.business.sync.SyncDataSourceUseCase
import io.github.lumklar.sortrss.common.domain.model.article.ArticleId
import io.github.lumklar.sortrss.common.domain.model.article.ArticleKeywordRepository
import io.github.lumklar.sortrss.common.domain.model.article.ArticleRepository
import io.github.lumklar.sortrss.common.domain.model.article.ReadingEventRepository
import io.github.lumklar.sortrss.common.domain.model.article.UserArticleStateRepository
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceFeedSubscriptionRepository
import io.github.lumklar.sortrss.common.domain.model.datasource.DataSourceRepository
import io.github.lumklar.sortrss.common.domain.model.feed.FeedId
import io.github.lumklar.sortrss.common.domain.model.feed.FeedRepository
import io.github.lumklar.sortrss.common.domain.model.digest.DigestId
import io.github.lumklar.sortrss.common.domain.model.digest.DigestRepository
import io.github.lumklar.sortrss.common.domain.model.user.UserKeywordInterestRepository
import io.github.lumklar.sortrss.common.domain.shared.ability.IdGenerator
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleFingerprintStrategy
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleKeywordExtractor
import io.github.lumklar.sortrss.common.domain.shared.ability.article.ArticleRankingStrategy
import io.github.lumklar.sortrss.common.domain.shared.ability.datasource.FeedServiceFactory
import io.github.lumklar.sortrss.common.domain.service.ReadingCompletionPolicy
import io.github.lumklar.sortrss.server.application.service.DataSourceSyncApplicationService
import io.github.lumklar.sortrss.server.application.service.impl.DataSourceSyncApplicationServiceImpl
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** 业务用例与应用服务装配（用例实现在 common/business，仓储实现在 infrastructure）。 */
@Configuration
class BusinessUseCaseBeanConfig {
    @Bean
    fun syncDataSourceUseCase(
        dataSourceRepository: DataSourceRepository,
        feedRepository: FeedRepository,
        articleRepository: ArticleRepository,
        articleKeywordRepository: ArticleKeywordRepository,
        subscriptionRepository: DataSourceFeedSubscriptionRepository,
        feedServiceFactory: FeedServiceFactory,
        fingerprintStrategy: ArticleFingerprintStrategy,
        keywordExtractor: ArticleKeywordExtractor,
        articleIdGenerator: IdGenerator<ArticleId>,
        feedIdGenerator: IdGenerator<FeedId>
    ): SyncDataSourceUseCase = SyncDataSourceUseCase(
        dataSourceRepository = dataSourceRepository,
        feedRepository = feedRepository,
        articleRepository = articleRepository,
        articleKeywordRepository = articleKeywordRepository,
        subscriptionRepository = subscriptionRepository,
        feedServiceFactory = feedServiceFactory,
        fingerprintStrategy = fingerprintStrategy,
        keywordExtractor = keywordExtractor,
        articleIdGenerator = articleIdGenerator,
        feedIdGenerator = feedIdGenerator
    )

    @Bean
    fun dataSourceSyncApplicationService(
        useCase: SyncDataSourceUseCase,
        dataSourceRepository: DataSourceRepository,
        schedulePolicy: DataSourceSyncSchedulePolicy
    ): DataSourceSyncApplicationService = DataSourceSyncApplicationServiceImpl(
        useCase = useCase,
        dataSourceRepository = dataSourceRepository,
        schedulePolicy = schedulePolicy
    )

    @Bean
    fun generateDigestUseCase(
        dataSourceRepository: DataSourceRepository,
        articleRepository: ArticleRepository,
        articleKeywordRepository: ArticleKeywordRepository,
        interestRepository: UserKeywordInterestRepository,
        digestRepository: DigestRepository,
        rankingStrategy: ArticleRankingStrategy,
        schedulePolicy: DigestSchedulePolicy,
        digestIdGenerator: IdGenerator<DigestId>
    ): GenerateDigestUseCase = GenerateDigestUseCase(
        dataSourceRepository = dataSourceRepository,
        articleRepository = articleRepository,
        articleKeywordRepository = articleKeywordRepository,
        interestRepository = interestRepository,
        digestRepository = digestRepository,
        rankingStrategy = rankingStrategy,
        schedulePolicy = schedulePolicy,
        digestIdGenerator = digestIdGenerator
    )

    @Bean
    fun recordReadingEventUseCase(
        readingEventRepository: ReadingEventRepository,
        stateRepository: UserArticleStateRepository,
        articleRepository: ArticleRepository,
        articleKeywordRepository: ArticleKeywordRepository,
        interestRepository: UserKeywordInterestRepository,
        completionPolicy: ReadingCompletionPolicy
    ): RecordReadingEventUseCase = RecordReadingEventUseCase(
        readingEventRepository = readingEventRepository,
        stateRepository = stateRepository,
        articleRepository = articleRepository,
        articleKeywordRepository = articleKeywordRepository,
        interestRepository = interestRepository,
        completionPolicy = completionPolicy
    )
}
