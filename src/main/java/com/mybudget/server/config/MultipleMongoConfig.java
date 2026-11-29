package com.mybudget.server.config;


import com.mongodb.client.MongoClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory;
import org.springframework.util.StringUtils;


@Configuration
public class MultipleMongoConfig {
    static final String ATLAS_URI = "spring.data.mongodb.atlas.uri";

    @Value("${spring.data.mongodb.local.uri:mongodb://localhost:27017}")
    private String localUrl;

    @Value("${" + ATLAS_URI + ":}")
    private String atlasUrl;

    @Value("${app.mongodb.local.database:myBudget_db}")
    private String localDb;

    @Value("${app.mongodb.atlas.database:mybudget}")
    private String atlasDb;

    @Primary
    @Bean(name = "mongoTemplate")
    public MongoTemplate localMongoTemplate() {
        return new MongoTemplate(new SimpleMongoClientDatabaseFactory(MongoClients.create(localUrl), localDb));
    }

    // only when MONGODB_ATLAS_URI is set: without it the app runs on the local database alone
    @Bean(name = "atlasMongoTemplate")
    @Conditional(AtlasConfigured.class)
    public MongoTemplate atlasMongoTemplate() {
        return new MongoTemplate(new SimpleMongoClientDatabaseFactory(MongoClients.create(atlasUrl), atlasDb));
    }

    static class AtlasConfigured implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return StringUtils.hasText(context.getEnvironment().getProperty(ATLAS_URI));
        }
    }
}
