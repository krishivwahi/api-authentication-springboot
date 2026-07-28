package com.monocloud.backend;

@FunctionalInterface
public interface MonoCloudAuthOptionsCustomizer {
    void customize(MonoCloudProperties properties);
}
