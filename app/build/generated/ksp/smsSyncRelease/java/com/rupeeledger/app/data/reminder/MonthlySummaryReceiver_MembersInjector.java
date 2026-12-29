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
public final class MonthlySummaryReceiver_MembersInjector implements MembersInjector<MonthlySummaryReceiver> {
  private final Provider<KharchaRepository> repositoryProvider;

  public MonthlySummaryReceiver_MembersInjector(Provider<KharchaRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  public static MembersInjector<MonthlySummaryReceiver> create(
      Provider<KharchaRepository> repositoryProvider) {
    return new MonthlySummaryReceiver_MembersInjector(repositoryProvider);
  }

  @Override
  public void injectMembers(MonthlySummaryReceiver instance) {
    injectRepository(instance, repositoryProvider.get());
  }

  @InjectedFieldSignature("com.rupeeledger.app.data.reminder.MonthlySummaryReceiver.repository")
  public static void injectRepository(MonthlySummaryReceiver instance,
      KharchaRepository repository) {
    instance.repository = repository;
  }
}
