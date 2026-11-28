package com.raices.config;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class NeonSchemaValidation {
    // Hibernate validates entity tables. The passport also reads this unmapped view.
    @Bean
    SmartInitializingSingleton validatePointBalanceView(JdbcTemplate jdbc) {
        return () -> jdbc.queryForList(
                "SELECT tourist_id, total_earned_points, available_points FROM tourist_point_balances WHERE false");
    }
}
