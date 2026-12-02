# Test — E2E (emulator + MockWebServer)

`:app` `src/androidTest` · custom runner using `HiltTestApplication`.

```kotlin
@TestInstallIn(components = [SingletonComponent::class], replaces = [BaseUrlModule::class])
@Module
object TestBaseUrlModule {
    val server = MockWebServer()
    @Provides @BaseUrl fun provideBaseUrl(): String = server.url("/").toString()
}

@HiltAndroidTest
class SearchToDetailTest {
    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun GIVEN_results_WHEN_user_searches_and_taps_THEN_detail_is_shown() {
        // enqueue search_shows.json and show_139.json in TestBaseUrlModule.server
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextInput("girls")
        composeRule.waitUntilExactlyOneExists(hasText("Girls"))
        composeRule.onNodeWithText("Girls").performClick()
        composeRule.onNodeWithTag(DetailTestTags.TITLE).assertTextEquals("Girls")
    }
}
```
JSON fixtures live in `src/androidTest/assets`. Exact MockWebServer API to verify against the OkHttp version.
