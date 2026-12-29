package com.rupeeledger.app.kharcha.backup;

import android.content.Context;
import com.rupeeledger.app.kharcha.data.KharchaPreferences;
import com.rupeeledger.app.kharcha.data.KharchaRepository;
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
public final class BackupManager_Factory implements Factory<BackupManager> {
  private final Provider<Context> contextProvider;

  private final Provider<KharchaRepository> repositoryProvider;

  private final Provider<KharchaPreferences> preferencesProvider;

  public BackupManager_Factory(Provider<Context> contextProvider,
      Provider<KharchaRepository> repositoryProvider,
      Provider<KharchaPreferences> preferencesProvider) {
    this.contextProvider = contextProvider;
    this.repositoryProvider = repositoryProvider;
    this.preferencesProvider = preferencesProvider;
  }

  @Override
  public BackupManager get() {
    return newInstance(contextProvider.get(), repositoryProvider.get(), preferencesProvider.get());
  }

  public static BackupManager_Factory create(Provider<Context> contextProvider,
      Provider<KharchaRepository> repositoryProvider,
      Provider<KharchaPreferences> preferencesProvider) {
    return new BackupManager_Factory(contextProvider, repositoryProvider, preferencesProvider);
  }

  public static BackupManager newInstance(Context context, KharchaRepository repository,
      KharchaPreferences preferences) {
    return new BackupManager(context, repository, preferences);
  }
}
