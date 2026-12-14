package com.xiaohongshu.auth.mapper.generated;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SampleMapper {
    String findName(int id);
    Sample find(int id);

    class Sample {
        private String displayName;
        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }
    }
}
