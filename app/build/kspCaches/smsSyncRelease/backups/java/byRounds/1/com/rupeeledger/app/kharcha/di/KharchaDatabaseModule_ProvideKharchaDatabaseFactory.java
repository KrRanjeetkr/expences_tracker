package com.rupeeledger.app.kharcha.di;

import android.content.Context;
import com.rupeeledger.app.kharcha.data.KharchaDatabase;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class KharchaDatabaseModule_ProvideKharchaDatabaseFactory implements Factory<KharchaDatabase> {
  private final Provider<Context> contextProvider;

  public KharchaDatabaseModule_ProvideKharchaDatabaseFactory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public KharchaDatabase get() {
    return provideKharchaDatabase(contextProvider.get());
  }

  public static KharchaDatabaseModule_ProvideKharchaDatabaseFactory create(
      Provider<Context> contextProvider) {
    return new KharchaDatabaseModule_ProvideKharchaDatabaseFactory(contextProvider);
  }

  public static KharchaDatabase provideKharchaDatabase(Context context) {
    return Preconditions.checkNotNullFromProvides(KharchaDatabaseModule.INSTANCE.provideKharchaDatabase(context));
  }
}
