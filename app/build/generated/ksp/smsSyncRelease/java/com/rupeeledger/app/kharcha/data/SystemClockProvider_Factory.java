package com.rupeeledger.app.kharcha.data;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation"
})
public final class SystemClockProvider_Factory implements Factory<SystemClockProvider> {
  @Override
  public SystemClockProvider get() {
    return newInstance();
  }

  public static SystemClockProvider_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static SystemClockProvider newInstance() {
    return new SystemClockProvider();
  }

  private static final class InstanceHolder {
    private static final SystemClockProvider_Factory INSTANCE = new SystemClockProvider_Factory();
  }
}
