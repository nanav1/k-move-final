package com.jpoparchive.back;

import com.jpoparchive.back.music.search.SearchDataProvider;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class BackApplicationTests {

	@MockitoBean
	private SearchDataProvider searchDataProvider;

	@Test
	void contextLoads() {
	}
}