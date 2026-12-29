package com.rupeeledger.app.data.reminder;

import com.rupeeledger.app.kharcha.data.KharchaRepository;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
public final class WeeklySummaryReceiver_MembersInjector implements MembersInjector<WeeklySummaryReceiver> {
  private final Provider<KharchaRepository> repositoryProvider;

  public WeeklySummaryReceiver_MembersInjector(Provider<KharchaRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  public static MembersInjector<WeeklySummaryReceiver> create(
      Provider<KharchaRepository> repositoryProvider) {
    return new WeeklySummaryReceiver_MembersInjector(repositoryProvider);
  }

  @Override
  public void injectMembers(WeeklySummaryReceiver instance) {
    injectRepository(instance, repositoryProvider.get());
  }

  @InjectedFieldSignature("com.rupeeledger.app.data.reminder.WeeklySummaryReceiver.repository")
  public static void injectRepository(WeeklySummaryReceiver instance,
      KharchaRepository repository) {
    instance.repository = repository;
  }
}
