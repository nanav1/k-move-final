package com.jpoparchive.back.music.dto.search;

import java.util.List;

public record SearchResponse<T>(
        List<T> items
) {}