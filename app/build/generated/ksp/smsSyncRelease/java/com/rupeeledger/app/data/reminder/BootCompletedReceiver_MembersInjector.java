package com.rupeeledger.app.data.reminder;

import com.rupeeledger.app.di.IoDispatcher;
import com.rupeeledger.app.kharcha.data.KharchaPreferences;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;
import kotlinx.coroutines.CoroutineDispatcher;

@QualifierMetadata("com.rupeeledger.app.di.IoDispatcher")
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
public final class BootCompletedReceiver_MembersInjector implements MembersInjector<BootCompletedReceiver> {
  private final Provider<KharchaPreferences> preferencesProvider;

  private final Provider<CoroutineDispatcher> ioDispatcherProvider;

  public BootCompletedReceiver_MembersInjector(Provider<KharchaPreferences> preferencesProvider,
      Provider<CoroutineDispatcher> ioDispatcherProvider) {
    this.preferencesProvider = preferencesProvider;
    this.ioDispatcherProvider = ioDispatcherProvider;
  }

  public static MembersInjector<BootCompletedReceiver> create(
      Provider<KharchaPreferences> preferencesProvider,
      Provider<CoroutineDispatcher> ioDispatcherProvider) {
    return new BootCompletedReceiver_MembersInjector(preferencesProvider, ioDispatcherProvider);
  }

  @Override
  public void injectMembers(BootCompletedReceiver instance) {
    injectPreferences(instance, preferencesProvider.get());
    injectIoDispatcher(instance, ioDispatcherProvider.get());
  }

  @InjectedFieldSignature("com.rupeeledger.app.data.reminder.BootCompletedReceiver.preferences")
  public static void injectPreferences(BootCompletedReceiver instance,
      KharchaPreferences preferences) {
    instance.preferences = preferences;
  }

  @InjectedFieldSignature("com.rupeeledger.app.data.reminder.BootCompletedReceiver.ioDispatcher")
  @IoDispatcher
  public static void injectIoDispatcher(BootCompletedReceiver instance,
      CoroutineDispatcher ioDispatcher) {
    instance.ioDispatcher = ioDispatcher;
  }
}
