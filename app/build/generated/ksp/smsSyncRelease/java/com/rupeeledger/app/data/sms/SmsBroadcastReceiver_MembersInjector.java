package com.rupeeledger.app.data.sms;

import com.rupeeledger.app.di.IoDispatcher;
import com.rupeeledger.app.kharcha.data.KharchaRepository;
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
public final class SmsBroadcastReceiver_MembersInjector implements MembersInjector<SmsBroadcastReceiver> {
  private final Provider<SmsParser> smsParserProvider;

  private final Provider<KharchaRepository> kharchaRepositoryProvider;

  private final Provider<CoroutineDispatcher> ioDispatcherProvider;

  public SmsBroadcastReceiver_MembersInjector(Provider<SmsParser> smsParserProvider,
      Provider<KharchaRepository> kharchaRepositoryProvider,
      Provider<CoroutineDispatcher> ioDispatcherProvider) {
    this.smsParserProvider = smsParserProvider;
    this.kharchaRepositoryProvider = kharchaRepositoryProvider;
    this.ioDispatcherProvider = ioDispatcherProvider;
  }

  public static MembersInjector<SmsBroadcastReceiver> create(Provider<SmsParser> smsParserProvider,
      Provider<KharchaRepository> kharchaRepositoryProvider,
      Provider<CoroutineDispatcher> ioDispatcherProvider) {
    return new SmsBroadcastReceiver_MembersInjector(smsParserProvider, kharchaRepositoryProvider, ioDispatcherProvider);
  }

  @Override
  public void injectMembers(SmsBroadcastReceiver instance) {
    injectSmsParser(instance, smsParserProvider.get());
    injectKharchaRepository(instance, kharchaRepositoryProvider.get());
    injectIoDispatcher(instance, ioDispatcherProvider.get());
  }

  @InjectedFieldSignature("com.rupeeledger.app.data.sms.SmsBroadcastReceiver.smsParser")
  public static void injectSmsParser(SmsBroadcastReceiver instance, SmsParser smsParser) {
    instance.smsParser = smsParser;
  }

  @InjectedFieldSignature("com.rupeeledger.app.data.sms.SmsBroadcastReceiver.kharchaRepository")
  public static void injectKharchaRepository(SmsBroadcastReceiver instance,
      KharchaRepository kharchaRepository) {
    instance.kharchaRepository = kharchaRepository;
  }

  @InjectedFieldSignature("com.rupeeledger.app.data.sms.SmsBroadcastReceiver.ioDispatcher")
  @IoDispatcher
  public static void injectIoDispatcher(SmsBroadcastReceiver instance,
      CoroutineDispatcher ioDispatcher) {
    instance.ioDispatcher = ioDispatcher;
  }
}
