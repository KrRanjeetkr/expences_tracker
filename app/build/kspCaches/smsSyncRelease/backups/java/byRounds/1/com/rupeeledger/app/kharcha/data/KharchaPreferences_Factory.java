package com.rupeeledger.app.kharcha.data;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class KharchaPreferences_Factory implements Factory<KharchaPreferences> {
  private final Provider<Context> contextProvider;

  public KharchaPreferences_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public KharchaPreferences get() {
    return newInstance(contextProvider.get());
  }

  public static KharchaPreferences_Factory create(Provider<Context> contextProvider) {
    return new KharchaPreferences_Factory(contextProvider);
  }

  public static KharchaPreferences newInstance(Context context) {
    return new KharchaPreferences(context);
  }
}
