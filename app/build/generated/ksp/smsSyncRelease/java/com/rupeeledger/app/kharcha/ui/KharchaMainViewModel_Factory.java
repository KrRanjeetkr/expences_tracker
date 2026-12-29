package com.rupeeledger.app.kharcha.ui;

import android.content.Context;
import com.rupeeledger.app.kharcha.backup.BackupManager;
import com.rupeeledger.app.kharcha.data.ClockProvider;
import com.rupeeledger.app.kharcha.data.KharchaRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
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
public final class KharchaMainViewModel_Factory implements Factory<KharchaMainViewModel> {
  private final Provider<KharchaRepository> repositoryProvider;

  private final Provider<BackupManager> backupManagerProvider;

  private final Provider<Context> appContextProvider;

  private final Provider<ClockProvider> clockProvider;

  public KharchaMainViewModel_Factory(Provider<KharchaRepository> repositoryProvider,
      Provider<BackupManager> backupManagerProvider, Provider<Context> appContextProvider,
      Provider<ClockProvider> clockProvider) {
    this.repositoryProvider = repositoryProvider;
    this.backupManagerProvider = backupManagerProvider;
    this.appContextProvider = appContextProvider;
    this.clockProvider = clockProvider;
  }

  @Override
  public KharchaMainViewModel get() {
    return newInstance(repositoryProvider.get(), backupManagerProvider.get(), appContextProvider.get(), clockProvider.get());
  }

  public static KharchaMainViewModel_Factory create(Provider<KharchaRepository> repositoryProvider,
      Provider<BackupManager> backupManagerProvider, Provider<Context> appContextProvider,
      Provider<ClockProvider> clockProvider) {
    return new KharchaMainViewModel_Factory(repositoryProvider, backupManagerProvider, appContextProvider, clockProvider);
  }

  public static KharchaMainViewModel newInstance(KharchaRepository repository,
      BackupManager backupManager, Context appContext, ClockProvider clock) {
    return new KharchaMainViewModel(repository, backupManager, appContext, clock);
  }
}
