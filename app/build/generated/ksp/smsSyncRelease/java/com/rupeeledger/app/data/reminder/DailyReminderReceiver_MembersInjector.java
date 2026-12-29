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
public final class DailyReminderReceiver_MembersInjector implements MembersInjector<DailyReminderReceiver> {
  private final Provider<KharchaRepository> repositoryProvider;

  public DailyReminderReceiver_MembersInjector(Provider<KharchaRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  public static MembersInjector<DailyReminderReceiver> create(
      Provider<KharchaRepository> repositoryProvider) {
    return new DailyReminderReceiver_MembersInjector(repositoryProvider);
  }

  @Override
  public void injectMembers(DailyReminderReceiver instance) {
    injectRepository(instance, repositoryProvider.get());
  }

  @InjectedFieldSignature("com.rupeeledger.app.data.reminder.DailyReminderReceiver.repository")
  public static void injectRepository(DailyReminderReceiver instance,
      KharchaRepository repository) {
    instance.repository = repository;
  }
}
