package com.group42.utils;

import com.group42.model.entity.User;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LambdaMigrationTest {
    @Test
    void preservesPropertyExtractionWithTheUpdatedMyBatisClassLoaderApi() {
        assertEquals("userName", LambdaExtractUtils.getFieldName(User::getUserName));
    }
}
