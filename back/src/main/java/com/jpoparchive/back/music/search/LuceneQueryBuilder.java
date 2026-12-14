package com.jpoparchive.back.music.search;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

@Component
// Lucene 검색 조건 구성
public class LuceneQueryBuilder {

    public String build(String type, String query){
        query = query.replace("\\", "\\\\");
        query = query.replace("\"", "\\\"");
        if("artist".equals(type)) return "artist:\""+query+"\"";
        else if("release-group".equals(type)) return "releasegroup:\""+query+"\"";
        else if ("recording".equals(type)) return "recording:\""+query+"\"";
        else throw new BusinessException(ErrorCode.BAD_REQUEST);
    }

    // 특수 문자 처리
//    private String escape(String query){
//
//    }
}
