package com.rupeeledger.app.kharcha.data;

import android.content.Context;
import com.rupeeledger.app.data.sms.SmsParser;
import com.rupeeledger.app.data.sms.SmsReader;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;
import kotlinx.coroutines.CoroutineDispatcher;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata({
    "dagger.hilt.android.qualifiers.ApplicationContext",
    "com.rupeeledger.app.di.IoDispatcher"
})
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
public final class KharchaRepository_Factory implements Factory<KharchaRepository> {
  private final Provider<Context> contextProvider;

  private final Provider<KharchaDatabase> databaseProvider;

  private final Provider<KharchaPreferences> preferencesProvider;

  private final Provider<SmsParser> smsParserProvider;

  private final Provider<SmsReader> smsReaderProvider;

  private final Provider<ClockProvider> clockProvider;

  private final Provider<CoroutineDispatcher> ioDispatcherProvider;

  public KharchaRepository_Factory(Provider<Context> contextProvider,
      Provider<KharchaDatabase> databaseProvider, Provider<KharchaPreferences> preferencesProvider,
      Provider<SmsParser> smsParserProvider, Provider<SmsReader> smsReaderProvider,
      Provider<ClockProvider> clockProvider, Provider<CoroutineDispatcher> ioDispatcherProvider) {
    this.contextProvider = contextProvider;
    this.databaseProvider = databaseProvider;
    this.preferencesProvider = preferencesProvider;
    this.smsParserProvider = smsParserProvider;
    this.smsReaderProvider = smsReaderProvider;
    this.clockProvider = clockProvider;
    this.ioDispatcherProvider = ioDispatcherProvider;
  }

  @Override
  public KharchaRepository get() {
    return newInstance(contextProvider.get(), databaseProvider.get(), preferencesProvider.get(), smsParserProvider.get(), smsReaderProvider.get(), clockProvider.get(), ioDispatcherProvider.get());
  }

  public static KharchaRepository_Factory create(Provider<Context> contextProvider,
      Provider<KharchaDatabase> databaseProvider, Provider<KharchaPreferences> preferencesProvider,
      Provider<SmsParser> smsParserProvider, Provider<SmsReader> smsReaderProvider,
      Provider<ClockProvider> clockProvider, Provider<CoroutineDispatcher> ioDispatcherProvider) {
    return new KharchaRepository_Factory(contextProvider, databaseProvider, preferencesProvider, smsParserProvider, smsReaderProvider, clockProvider, ioDispatcherProvider);
  }

  public static KharchaRepository newInstance(Context context, KharchaDatabase database,
      KharchaPreferences preferences, SmsParser smsParser, SmsReader smsReader, ClockProvider clock,
      CoroutineDispatcher ioDispatcher) {
    return new KharchaRepository(context, database, preferences, smsParser, smsReader, clock, ioDispatcher);
  }
}
