package com.xiaohongshu.search.service;

import com.xiaohongshu.search.api.IkDictionaryView;
/** Persistence and remote-feed access for the custom IK dictionary. */
public interface IkDictionaryService {
    IkDictionaryView getDictionary();

    IkDictionaryView replaceDictionary(Iterable<String> words);

    String getRemoteDictionary();

    long getLastModified();

    String getEtag();

}
