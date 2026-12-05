package com.dsh.borderblocks.api;

import java.util.Collection;
import java.util.function.BiConsumer;

/**
 * 边界持久化接口。
 */
public interface BorderStorage {

    /** 读取存储中所有边界，逐个交给 consumer。 */
    void load(BiConsumer<String, Border> consumer);

    /** 保存所有边界。 */
    void save(Collection<Border> borders);
}
