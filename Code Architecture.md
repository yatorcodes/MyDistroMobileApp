> **Key Architecture Pillars:** Clean Architecture + MVVM, Unidirectional Data Flow (UDF), Jetpack Compose, Kotlin Coroutines & Flow, Hilt Dependency Injection, Room Database Cache, Retrofit + OkHttp.

## 1. ARCHITECTURE MAP

### 1.1 Package Structure & Responsibilities

```
app/src/main/java/com/emmanuelyator/mydistro/
│
├── MainActivity.kt                     # Single Activity host, edge-to-edge config, entry point
├── MyDistroApp.kt                      # Application class with @HiltAndroidApp
│
├── core/                               # Cross-cutting foundational modules
│   ├── common/                         # Shared primitives, result models, validation
│   │   ├── DataResult.kt               # Sealed interface DataResult<T> & AppError hierarchy
│   │   ├── UiState.kt                  # Sealed interface UiState<T> (Loading, Success, Empty, Error)
│   │   └── Validators.kt               # Regex-based phone (Kenyan E.164), email, and password rules
│   │
│   ├── database/                       # Local Room database & offline caching layer
│   │   ├── AppDatabase.kt              # RoomDatabase abstract class
│   │   ├── DatabaseModule.kt           # Hilt module providing AppDatabase and TripDao
│   │   ├── RoomConverters.kt           # Gson type converters for embedded JSON lists and enums
│   │   ├── TripDao.kt                  # DAO interface with reactive Flow queries & atomic replaceAll
│   │   └── TripEntity.kt               # SQLite @Entity table cached_trips + toDomain()/toEntity()
│   │
│   ├── designsystem/                   # Atomic UI components, tokens, typography, colors
│   │   ├── component/                  # Buttons, Cards, OtpInput, AppBars, StatusBadge, Progress
│   │   └── theme/                      # MyDistroColors, Dimens, Shape, Type, Theme, Spacing
│   │
│   ├── model/                          # Pure domain models (zero Android framework dependencies)
│   │   ├── Order.kt                    # Order data class with calculated currency formatting
│   │   ├── OrderStatus.kt              # Backend-aligned order status enum & timeline sequence
│   │   ├── Product.kt                  # CategoryGroup, ProductCategory, Product catalog models
│   │   ├── Trip.kt                     # Trip, TripStop, TripItem, TripLocation, TripStatus, StopStatus
│   │   └── UserRole.kt                 # UserRole enum (DRIVER, CUSTOMER, etc.) & Driver profile
│   │
│   └── network/                        # HTTP client infrastructure
│       ├── ApiService.kt               # Base / legacy Retrofit definition
│       ├── AuthInterceptor.kt          # OkHttp interceptor injecting Bearer JWT & handling 401s
│       ├── NetworkModule.kt            # Hilt module providing OkHttpClient, Retrofit, and ApiServices
│       └── TokenStore.kt               # TokenStore interface, PersistentTokenStore, AuthEventBus
│
├── feature/                            # Feature-packaged presentation and domain slices
│   ├── auth/                           # Authentication feature slice
│   │   ├── data/                       # AuthApiService, NetworkAuthRepository, MockAuthRepository
│   │   ├── di/                         # AuthModule (binds NetworkAuthRepository)
│   │   └── domain/                     # AuthRepository interface & AuthSession data class
│   │
│   ├── customer/                       # Customer experience feature slice
│   │   ├── cart/                       # CustomerCartRoute, CustomerCartViewModel, UI state
│   │   ├── data/                       # CustomerApiService, MockCatalogRepository, InMemoryCartRepository
│   │   ├── di/                         # CustomerModule (binds CatalogRepository, CartRepository)
│   │   ├── domain/                     # CatalogRepository, CartRepository interfaces
│   │   ├── home/                       # CustomerHomeScreen, CustomerHomeViewModel, BrowseUiState
│   │   ├── login/                      # CustomerLoginScreen, CustomerLoginViewModel
│   │   ├── orders/                     # CustomerOrdersRoute, CustomerOrderStatusRoute
│   │   ├── profile/                    # Profile sub-routes (Addresses, Help, Privacy, ViewModel)
│   │   └── signup/                     # CustomerSignupScreen, CustomerOtpVerificationScreen, ViewModels
│   │
│   ├── distributor/                    # Distributor web-link placeholders & upload routes
│   │   ├── DistributorHomeRoute.kt
│   │   └── DistributorUploadPhotosRoute.kt
│   │
│   ├── driver/                         # Driver delivery experience feature slice
│   │   ├── component/                  # TripCard component
│   │   ├── data/                       # TripApiService, NetworkTripRepository, MockTripRepository
│   │   ├── deliveryconfirmation/       # DeliveryConfirmationScreen, DeliveryConfirmationViewModel
│   │   ├── di/                         # DriverModule (binds NetworkTripRepository)
│   │   ├── domain/                     # TripRepository interface
│   │   ├── login/                      # DriverLoginScreen, DriverLoginViewModel
│   │   ├── map/                        # DriverMapRoute, DriverMapViewModel, RouteFetcher (Mapbox)
│   │   ├── profile/                    # DriverProfileRoute, DriverProfileViewModel
│   │   ├── tripdetails/                # TripDetailsScreen, TripDetailsViewModel
│   │   └── trips/                      # DriverTripsScreen, DriverTripsViewModel
│   │
│   ├── placeholder/                    # ComingSoonScreen for unimplemented routes
│   ├── rolepicker/                     # RoleSelectionScreen (Driver vs Customer selector)
│   └── splash/                         # SplashScreen, SplashViewModel (Session routing)
│
└── navigation/                         # Centralized navigation graph and route definitions
    ├── MyDistroNavGraph.kt             # Single NavHost, animated transitions, bottom shells
    └── Routes.kt                       # Object defining destination route constants and typed arguments
```

---

### 1.2 Data Flow & System Connection Diagram

The architecture enforces a strict **Unidirectional Data Flow (UDF)**. Events bubble up from Composables to ViewModels; state flows down from Repositories through ViewModels to Composables as immutable `StateFlow` streams.

```
       ┌────────────────────────────────────────────────────────┐
       │                    JETPACK COMPOSE UI                   │
       │  (DriverTripsScreen / CustomerCartRoute / OtpInput)    │
       └──────────────┬────────────────────────▲────────────────┘
                      │ User Event             │ StateFlow<UiState<T>>
                      │ (onClick, onOtpChange) │ (recomposition trigger)
                      ▼                        │
       ┌───────────────────────────────────────┴────────────────┐
       │                   VIEWMODEL LAYER                      │
       │ (DriverTripsViewModel / CustomerCartViewModel)         │
       │ - Survives configuration changes                       │
       │ - StateFlow / MutableStateFlow state holders           │
       │ - viewModelScope coroutines for async jobs             │
       │ - Maps raw domain data to UiState / UiModels           │
       └──────────────┬────────────────────────▲────────────────┘
                      │ Call suspend / observe │ Flow<DomainModel> /
                      │ (confirmStopDelivery)  │ DataResult<T>
                      ▼                        │
       ┌───────────────────────────────────────┴────────────────┐
       │             REPOSITORY LAYER (DOMAIN / DATA)           │
       │  (TripRepository ◄── NetworkTripRepository / Mock)     │
       │ - Single source of truth                               │
       │ - In-memory MutableStateFlow cache                     │
       │ - Error translation (Exceptions -> AppError)           │
       └──────────────┬────────────────────────▲────────────────┘
                      │                        │
         Network Call │          Observe/Query │ Cache Update
      (via Retrofit)  │              (via Flow)│ (write-through)
                      ▼                        │
       ┌──────────────────────────┐    ┌───────┴────────────────┐
       │     NETWORK (REMOTE)     │    │     DATABASE (LOCAL)   │
       │  Retrofit ApiService     │    │  Room: TripDao         │
       │  OkHttpClient            │    │  AppDatabase           │
       │  AuthInterceptor (JWT)   │    │  TripEntity (SQLite)   │
       │  Spring Boot Backend     │    │  Offline Read Cache    │
       └──────────────────────────┘    └────────────────────────┘
```

---

## 2. KEY FLOWS TRACED STEP-BY-STEP

### Flow A: Login & Signup Flow

#### 1. Splash & Role Selection
1. **Entry Point:** `MainActivity.onCreate()` sets `MyDistroNavGraph()` as root content.
2. `MyDistroNavGraph.kt` starts at `Routes.SPLASH`.
3. `SplashScreen.kt` calls `SplashViewModel.getNextRoute()`.
4. `SplashViewModel.kt` reads `authRepository.session.value`:
   - If `UserRole.DRIVER` $\rightarrow$ navigates to `Routes.DRIVER_TRIPS`.
   - If `UserRole.CUSTOMER` $\rightarrow$ navigates to `Routes.CUSTOMER_HOME`.
   - If `null` $\rightarrow$ navigates to `Routes.ROLE_SELECTION` (`RoleSelectionScreen.kt`).
5. On `RoleSelectionScreen`, user chooses **Driver** (`Routes.DRIVER_LOGIN`) or **Customer** (`Routes.CUSTOMER_LOGIN`).

#### 2. Driver Login
1. **View:** `DriverLoginScreen.kt` collects `DriverLoginViewModel.uiState`.
2. **Action:** User enters phone/email and password, then taps "Sign In" $\rightarrow$ triggers `DriverLoginViewModel.onSubmit()`.
3. **Validation:** `DriverLoginViewModel` uses `Validators.isValidPhoneOrEmail()` and `PasswordRules.validate()`. If invalid, sets `identifierError` or `passwordError` in `DriverLoginUiState`.
4. **Execution:** If valid, `viewModelScope.launch` calls `authRepository.loginDriver(identifier, password)`.
5. **Data Layer:** `NetworkAuthRepository.performLogin()` executes:
   - Retrofit POST request via `AuthApiService.login(LoginRequest(phoneOrEmail, password))`.
   - On HTTP 200:
     - Extracts `accessToken` from `AuthResponse`.
     - Calls `tokenStore.save(body.accessToken)` (`PersistentTokenStore` writes to `SharedPreferences`).
     - Builds `AuthSession(userId, role, displayName, ...)` and updates `_session.value`.
     - Returns `DataResult.Success(session)`.
6. **Navigation:** `DriverLoginViewModel` receives `DataResult.Success` and posts `DriverLoginEvent.LoginSucceeded` into its `Channel`.
7. `DriverLoginRoute` observes `events` and executes `onLoginSuccess()`, navigating to `Routes.DRIVER_TRIPS` with backstack cleared.

#### 3. Customer Signup & OTP Verification
1. **View:** `CustomerSignupScreen.kt` collects `CustomerSignupViewModel.uiState`.
2. **Action:** User inputs Full Name, Phone, Email, Password, and Confirm Password $\rightarrow$ taps "Create Account".
3. **Dialog:** `CustomerSignupViewModel.onRegisterClicked()` validates passwords match and opens OTP channel picker (SMS vs WhatsApp) by setting `showOtpMethodDialog = true`.
4. **Execution:** User selects method $\rightarrow$ calls `CustomerSignupViewModel.register(method)`.
   - Calls `authRepository.registerCustomer(...)`.
   - `NetworkAuthRepository.registerCustomer()` calls `AuthApiService.register(RegisterRequest(...))`.
   - If HTTP 200, returns `DataResult.Success(userId)`. ViewModel sets `isSuccess = true`.
5. **Navigation:** `CustomerSignupRoute` observes `isSuccess` and navigates to `Routes.customerOtp(phoneNumber)`.
6. **OTP Verification:** `CustomerOtpVerificationScreen.kt` calls `CustomerOtpViewModel.verifyOtp()`.
   - Calls `authRepository.verifyOtp(identifier, otp)`.
   - `NetworkAuthRepository.verifyOtp()` calls `AuthApiService.verifyAccount(VerifyOtpRequest(identifier, otp))`.
   - On success: saves token via `tokenStore.save()`, sets `_session.value = session`, returns `DataResult.Success`.
   - `CustomerOtpViewModel` sets `isSuccess = true` $\rightarrow$ navigates to `Routes.CUSTOMER_HOME`.

---

### Flow B: Customer Places an Order

#### 1. Browsing and Adding to Cart
1. **View:** `CustomerHomeScreen.kt` displays categories and products.
2. **ViewModel:** `CustomerHomeViewModel.kt` combines:
   - `catalogRepository.observeGroups()`
   - Selected category/group filters and search query
   - `cartRepository.itemCount`
3. **Action:** User taps "Add" on a `ProductCard` $\rightarrow$ invokes `CustomerHomeViewModel.onAddToCart(productId)`.
4. **Data Layer:** Calls `cartRepository.addProduct(productId)` (`InMemoryCartRepository.kt`).
   - Increments quantity in `_quantities = MutableStateFlow<Map<String, Int>>`.
   - This emits an updated map to `cartRepository.quantities` and updates `cartRepository.itemCount`.
   - Bottom navigation badge on Cart tab dynamically updates via `cartItemCount` in `MyDistroNavGraph.kt`.

#### 2. Checkout & Order Creation
1. **View:** User opens Cart tab (`CustomerCartRoute.kt`).
2. **State Combination:** `CustomerCartViewModel.kt` combines `cartRepository.quantities` with `catalogRepository.observeProducts()` to build a list of `CartItemUiModel` and compute `grandTotal`.
3. **Initiation:** User clicks "Checkout" $\rightarrow$ opens M-Pesa bottom sheet (`ModalBottomSheet`). User types Kenyan phone number and taps "Pay KSh ...".
4. **Execution:** Calls `CustomerCartViewModel.onCheckout(phoneNumber, onComplete)`.
5. **API Step 1 (Create Order):**
   - Builds `OrderRequest(organizationId = "...", deliveryAddress = "...", items = [...])`.
   - Calls `CustomerApiService.createOrder(orderRequest)` (POST `/api/v1/orders`).
   - Returns `OrderResponse(id)`.
6. **API Step 2 (Trigger STK Push):**
   - Builds `PaymentInitiateRequest(orderId = id, phoneNumber = phoneNumber)`.
   - Calls `CustomerApiService.initiatePayment(paymentReq)` (POST `/api/v1/payments/initiate`).
   - Returns `PaymentInitiateResponse(checkoutRequestID, customerMessage)`.
7. **Cleanup & Callback:**
   - ViewModel clears cart via `cartRepository.clear()`.
   - Updates `_checkoutState` with `paymentMessage`.
   - Invokes `onComplete()`, triggering navigation to `Routes.CUSTOMER_ORDERS` where the new order appears in the order list.

---

### Flow C: Driver Confirms Delivery with OTP + Order Number

#### 1. Accessing Delivery Confirmation
1. **Driver Trips Dashboard:** Driver opens `DriverTripsScreen.kt`. `DriverTripsViewModel` collects `tripRepository.observeActiveTrips()`.
2. Driver clicks an active trip card $\rightarrow$ navigates to `Routes.driverTripDetails(tripId)` (`TripDetailsScreen.kt`).
3. Driver inspects stops and clicks "Confirm Delivery" on the pending/in-progress stop $\rightarrow$ navigates to:
   `Routes.driverDeliveryConfirmation(tripId, stopId)`.

#### 2. ViewModel Initialization
1. `DeliveryConfirmationRoute.kt` binds `DeliveryConfirmationViewModel`.
2. In `DeliveryConfirmationViewModel`:
   - Retrieves `tripId` and `stopId` from `SavedStateHandle`:
     ```kotlin
     private val tripId: String = checkNotNull(savedStateHandle[Routes.Args.TRIP_ID])
     private val stopId: String = checkNotNull(savedStateHandle[Routes.Args.STOP_ID])
     ```
   - In `init { loadStop() }`, launches a coroutine to fetch the trip from `tripRepository.observeTrip(tripId).first()`.
   - Finds the target `TripStop` where `it.id == stopId`.
   - Populates `_uiState.value = DeliveryConfirmationUiState(trip = trip, stop = stop)`.

#### 3. Verification & UI Context
1. `DeliveryConfirmationScreen.kt` renders `DeliveryContextCard`:
   - Displays `stop.orderNumber?.let { "Order $it" }` (e.g., "Order ORD-8491").
   - Displays stop location name, address, and `stop.contactName`.
2. Driver asks customer for their OTP code.
3. Driver inputs digits into `OtpInput`. `onOtpChange(value)` updates `uiState.otp`.

#### 4. Submission & State Update
1. Driver taps "Confirm Delivery" (or hits Done on keyboard) $\rightarrow$ triggers `DeliveryConfirmationViewModel.onConfirm()`.
2. **Guards:** Checks `canSubmit` (`otp.length == 6 && !isSubmitting && !isConfirmed`). Prevents double submissions.
3. Sets `isSubmitting = true`.
4. Calls `tripRepository.confirmStopDelivery(tripId, stopId, otp)`.
5. **Inside `NetworkTripRepository.confirmStopDelivery`:**
   - Calls `TripApiService.confirmStopDelivery(tripId, stopId, ConfirmStopRequest(otp))` via POST `/api/v1/trips/{tripId}/stops/{stopId}/confirm`.
   - If HTTP 200:
     - Returns `updatedTrip` from server where stop status is `StopStatus.COMPLETED`.
     - Updates in-memory `trips` StateFlow:
       `trips.value = trips.value.map { if (it.id == tripId) updatedTrip else it }`
     - Returns `DataResult.Success(updatedTrip)`.
   - If HTTP 400: returns `DataResult.Failure(AppError.Validation("That OTP is not correct..."))`.
6. **ViewModel Reaction:**
   - On Success: sets `isSubmitting = false`, `isConfirmed = true`, updates `trip` and `stop`.
   - On Failure: sets `isSubmitting = false`, `otpError = result.error.message`.
7. **UI Reaction:**
   - Top bar changes title to "Delivery Confirmed" and hides the Back button.
   - Screen renders `SuccessBody` with animated checkmark and trip completion summary.
   - Driver taps "Done" $\rightarrow$ navigates back to Trip Details or Trips Dashboard. Because `TripRepository` is a single-source-of-truth `Flow`, the dashboard progress bar has already updated automatically!

---

## 3. CLASS-BY-CLASS NOTES FOR THE 15 MOST CRITICAL CLASSES

### 1. `MainActivity` (`MainActivity.kt`)
* **What it does:** The single activity host for the entire application. Configures edge-to-edge rendering and hosts `MyDistroTheme` and `MyDistroNavGraph`.
* **Dependencies:** `ComponentActivity`, Hilt (`@AndroidEntryPoint`), Compose runtime.
* **Who uses it:** Android OS lifecycle entry point.
* **Design Rationale:** Follows Android's modern single-activity pattern. Avoids multi-activity fragment transaction overhead. Edge-to-edge drawing is configured at root so hero screens can draw behind system bars while content screens respect system window insets.

### 2. `MyDistroNavGraph` (`navigation/MyDistroNavGraph.kt`)
* **What it does:** Central navigation graph coordinating all 20+ routes, transitions, and shared bottom navigation shells for drivers and customers.
* **Dependencies:** `NavHostController`, `CustomerCartViewModel` (to read cart count for badge), `DriverShellRoutes`, `CustomerShellRoutes`.
* **Who uses it:** Invoked in `MainActivity.setContent`.
* **Design Rationale:** Combines driver and customer bottom bar navigation inside a single NavHost rather than nested navigation controllers. This eliminates navigation controller synchronization issues and ensures modal/detail routes are genuinely full-screen without nested scaffolding bugs.

### 3. `AuthInterceptor` (`core/network/AuthInterceptor.kt`)
* **What it does:** OkHttp Interceptor that injects `Authorization: Bearer <token>` into outgoing HTTP requests and listens for HTTP 401 Unauthorized responses.
* **Dependencies:** `TokenStore`, `AuthEventBus`.
* **Who uses it:** Registered in `NetworkModule.provideOkHttpClient`.
* **Design Rationale:** Centralizes token injection and session expiration handling. Individual repositories and API calls do not need boilerplate auth code. On a 401, it automatically clears the token and notifies `AuthEventBus`, allowing the app to log the user out globally without individual screens knowing about HTTP status codes.

### 4. `PersistentTokenStore` (`core/network/TokenStore.kt`)
* **What it does:** Implements the `TokenStore` interface using Android `SharedPreferences` to persist JWT access tokens across app restarts.
* **Dependencies:** Android `Context` (`@ApplicationContext`).
* **Who uses it:** `AuthInterceptor`, `NetworkAuthRepository`.
* **Design Rationale:** Programmed to an interface (`TokenStore`). This decouples network security from the storage mechanism. In production, replacing `PersistentTokenStore` with `EncryptedSharedPreferences` or Android Keystore requires only updating the Hilt `@Binds` in `TokenStoreModule`, with zero changes to interceptors or repositories.

### 5. `AppDatabase` & `TripDao` (`core/database/DatabaseModule.kt`, `TripDao.kt`)
* **What it does:** Room database configuration and Data Access Object for local caching of driver trips.
* **Dependencies:** AndroidX Room, `RoomConverters`, `TripEntity`.
* **Who uses it:** `NetworkTripRepository`, `MockTripRepository`.
* **Design Rationale:** Uses SQLite via Room for offline resilience. `TripDao` exposes `observeTrips(): Flow<List<TripEntity>>` for reactive querying, and `@Transaction suspend fun replaceAll(trips)` to execute an atomic cache wipe-and-replace, ensuring drivers never see partial or torn cache updates.

### 6. `TripEntity` (`core/database/TripEntity.kt`)
* **What it does:** SQLite table representation (`cached_trips`) of a `Trip`. Provides bi-directional mapping functions `toDomain()` and `Trip.toEntity()`.
* **Dependencies:** Room annotations (`@Entity`, `@PrimaryKey`), domain models (`Trip`, `TripStop`, `TripItem`).
* **Who uses it:** `TripDao`, `RoomConverters`.
* **Design Rationale:** Stops and freight items are stored as serialized JSON strings via `RoomConverters` rather than relational 1-to-many child tables. Because this is a read-through offline cache replaced wholesale on every refresh, relational normalization would add JOIN overhead with zero querying benefits.

### 7. `NetworkAuthRepository` (`feature/auth/data/NetworkAuthRepository.kt`)
* **What it does:** Production implementation of `AuthRepository`. Handles driver login, customer login, customer registration, and OTP verification via `AuthApiService`.
* **Dependencies:** `AuthApiService`, `TokenStore`.
* **Who uses it:** Injected into `DriverLoginViewModel`, `CustomerLoginViewModel`, `CustomerSignupViewModel`, `CustomerOtpViewModel`, `SplashViewModel`.
* **Design Rationale:** Keeps auth tokens internal and only exposes a clean `StateFlow<AuthSession?>`. Screens never inspect raw JWT tokens. Implements error mapping from HTTP error codes to strongly typed `AppError` instances (`InvalidCredentials`, `Network`, `Validation`).

### 8. `NetworkTripRepository` (`feature/driver/data/NetworkTripRepository.kt`)
* **What it does:** Implementation of `TripRepository`. Manages active and historical trips for drivers, coordinates network sync with API, updates in-memory `MutableStateFlow`, and persists to Room.
* **Dependencies:** `TripApiService`, `TripDao`.
* **Who uses it:** `DriverTripsViewModel`, `TripDetailsViewModel`, `DeliveryConfirmationViewModel`, `DriverMapViewModel`.
* **Design Rationale:** Acts as a Single Source of Truth. It holds an in-memory `MutableStateFlow<List<Trip>>` that splits into `observeActiveTrips()` and `observeTripHistory()`. When `confirmStopDelivery()` succeeds, updating the local state automatically updates every observing screen in the app simultaneously.

### 9. `MockCatalogRepository` & `InMemoryCartRepository` (`feature/customer/data/MockCatalogRepository.kt`)
* **What it does:** Supplies category hierarchy, product filtering, and cart mutation methods (`addProduct`, `removeProduct`, `updateQuantity`).
* **Dependencies:** In-memory mock datasets (`MockCatalogData`).
* **Who uses it:** `CustomerHomeViewModel`, `CustomerCartViewModel`.
* **Design Rationale:** Clean separation between catalog browsing (read-only queries) and cart modifications (state mutations). `InMemoryCartRepository` exposes `quantities: Flow<Map<String, Int>>` and calculated `itemCount: Flow<Int>`, allowing cart count badges and cart totals to compute reactively.

### 10. `CustomerLoginViewModel` (`feature/customer/login/CustomerLoginViewModel.kt`)
* **What it does:** Manages input validation and login execution for customers. Emits state via `uiState: StateFlow<CustomerLoginUiState>` and one-off events via `events: Flow<CustomerLoginEvent>`.
* **Dependencies:** `AuthRepository`.
* **Who uses it:** `CustomerLoginRoute` / `CustomerLoginScreen`.
* **Design Rationale:** Implements the MVI/MVVM pattern separating state from events. Field validation occurs before network dispatch. Navigation events use a buffered `Channel` consumed as a `Flow` so login events are never replayed upon screen rotation.

### 11. `CustomerCartViewModel` (`feature/customer/cart/CustomerCartViewModel.kt`)
* **What it does:** Aggregates cart items with catalog product details, computes totals, handles quantity changes, and coordinates two-phase checkout (order creation + M-Pesa STK push).
* **Dependencies:** `CartRepository`, `CatalogRepository`, `CustomerApiService`.
* **Who uses it:** `CustomerCartRoute` / `CustomerCartScreen`.
* **Design Rationale:** Uses `combine()` to join cart quantities with catalog products and checkout progress into a single `CartUiState`. Checkout coordinates order creation followed by payment initiation in a single coroutine job with comprehensive error catching.

### 12. `DriverTripsViewModel` (`feature/driver/trips/DriverTripsViewModel.kt`)
* **What it does:** State holder for the driver dashboard. Observes active trips, trip history, driver profile info, and pull-to-refresh state.
* **Dependencies:** `TripRepository`, `AuthRepository`.
* **Who uses it:** `DriverTripsRoute` / `DriverTripsScreen`.
* **Design Rationale:** Uses reactive flow combination (`combine`) to build `DriverTripsUiState`. Converts raw data streams into `UiState<List<Trip>>` with explicit `Loading`, `Empty`, and `Success` states. Differentiates initial load failure from refresh failure so drivers never lose sight of loaded trips when a background refresh fails.

### 13. `DeliveryConfirmationViewModel` (`feature/driver/deliveryconfirmation/DeliveryConfirmationViewModel.kt`)
* **What it does:** Manages delivery closing via 6-digit OTP validation. Loads stop and trip details, checks inputs, and invokes confirmation.
* **Dependencies:** `SavedStateHandle`, `TripRepository`.
* **Who uses it:** `DeliveryConfirmationRoute` / `DeliveryConfirmationScreen`.
* **Design Rationale:** Extracts navigation parameters (`tripId`, `stopId`) directly from `SavedStateHandle`, surviving process death. Implements strict guards against double submissions (`canSubmit = otp.length == 6 && !isSubmitting && !isConfirmed`).

### 14. `OtpInput` (`core/designsystem/component/OtpInput.kt`)
* **What it does:** High-polish 6-box segmented OTP input component.
* **Dependencies:** Compose Foundation (`BasicTextField`), Material3.
* **Who uses it:** `DeliveryConfirmationScreen`, `CustomerOtpVerificationScreen`.
* **Design Rationale:** Instead of 6 separate text fields (which notoriously break backspace navigation, autofill, and paste functionality), it renders a single invisible `BasicTextField` overlaid on 6 decorative box composables. This preserves native keyboard handling, copy-paste, and SMS autofill while looking like segmented pin boxes.

### 15. `DataResult` & `AppError` (`core/common/DataResult.kt`)
* **What it does:** Generic outcome wrapper (`DataResult.Success` vs `DataResult.Failure`) and exhaustive domain error taxonomy (`AppError`).
* **Dependencies:** None (Pure Kotlin).
* **Who uses it:** All Repositories, ViewModels, and Data layers.
* **Design Rationale:** Independent of Kotlin's built-in `Result<T>` so that failures carry domain-level `AppError` objects rather than raw `Throwable` instances. Translates network exceptions at the boundary so UI layers never parse HTTP status codes or OkHttp socket exceptions.

---

## 4. VISIBILITY AUDIT

A critical evaluation of access modifiers (`public`, `internal`, `private`) across key properties and functions:

| File & Location | Identifier & Current Visibility | Why It Has This Visibility | Reviewer Verdict / Recommended Change |
|---|---|---|---|
| `DriverTripsViewModel.kt:53-56` | `private val selectedTab`, `private val refreshing`, `private val refreshError` | **Encapsulation:** Internal state must not be mutated directly from Composable screens. | **Correct.** Maintain `private`. Only exposed through the unified public `uiState: StateFlow`. |
| `DriverTripsViewModel.kt:63` | `val uiState: StateFlow<DriverTripsUiState>` (public) | The View needs read-only access to state to render UI. | **Correct.** Public read-only `StateFlow`. Prevents external mutation. |
| `DriverTripsViewModel.kt:130` | `private fun Flow<List<Trip>>.asListUiState()` | Extension function specific to this file’s mapping logic. | **Recommend change:** Move to `core/common/UiState.kt` and make `internal`. Other ViewModels (`TripDetailsViewModel`) duplicate this logic. |
| `NetworkAuthRepository.kt:22` | `private val _session = MutableStateFlow<AuthSession?>(null)` | Protects auth session from unauthorized external modification. | **Correct.** Backing property pattern. Exposes public read-only `override val session: StateFlow`. |
| `NetworkAuthRepository.kt:47` | `private suspend fun performLogin(...)` | Shared internal routine for customer and driver login logic. | **Correct.** Helper method should not be part of public repository API. |
| `PersistentTokenStore.kt:39` | `private val prefs: SharedPreferences` | Encapsulates Android storage mechanism inside the class. | **Correct.** Callers only invoke `accessToken()`, `save()`, `clear()`. |
| `AuthInterceptor.kt:51` | `private fun okhttp3.Request.skipsAuth(): Boolean` | Private extension function scoping auth URL checking to the interceptor. | **Correct.** Prevents polluting the global OkHttp `Request` namespace across the project. |
| `Routes.kt:34` | `private const val DRIVER_TRIP_DETAILS_BASE` | Internal routing prefix used only to construct parameterized routes. | **Correct.** Callers should use public helper functions `Routes.driverTripDetails(id)` instead of raw string templates. |
| `Routes.kt:75, 82` | `val DriverShellRoutes`, `val CustomerShellRoutes` (public top-level) | Read by `MyDistroNavGraph` to determine whether bottom navigation should render. | **Recommend change:** Change from top-level public to `internal val` inside `navigation` package, or nest within `Routes` object for cleaner namespace hygiene. |
| `DeliveryConfirmationViewModel.kt:46-47` | `private val tripId: String`, `private val stopId: String` | Captured from `SavedStateHandle` for internal ViewModel operations. | **Correct.** The View already possesses these from the route; ViewModel internal state should remain private. |
| `InMemoryCartRepository.kt:45` | `private val _quantities = MutableStateFlow(...)` | Protects mutable map of product IDs and quantities. | **Correct.** Exposes read-only `quantities: Flow<Map<String, Int>>`. |
| `Trip.kt:21-32` | `val completedStopCount`, `val progress`, `val activeStop` (public get()) | Domain-level computed properties on immutable data class. | **Correct.** Clean domain modeling; properties calculate derived state without storing duplicate mutable fields. |
| `Validators.kt:16, 18` | `private val KENYAN_PHONE`, `private val EMAIL` | Pre-compiled `Regex` patterns used internally by validation methods. | **Correct.** Performance optimization: instantiated once, hidden from outside callers. |
| `RoomConverters.kt:47-51` | `private companion object { val gson ... }` | Reusable Gson serializer instance and `TypeToken` definitions. | **Correct.** Reused safely across Room type conversions without public leakage. |

---

## 5. OOP & KOTLIN CONCEPTS WITH CODE REFERENCES

### 1. Encapsulation
* **Concept:** Restricting direct access to an object's internal components while bundling data with methods.
* **Code Reference 1:** `feature/driver/trips/DriverTripsViewModel.kt` (lines 53–56, 63–85).
  `selectedTab`, `driver`, `refreshing`, and `refreshError` are `private val MutableStateFlow`. Callers can only inspect state via public `uiState: StateFlow<DriverTripsUiState>` and mutate state via public methods `onTabSelected(tab)` and `refresh()`.
* **Code Reference 2:** `feature/customer/data/MockCatalogRepository.kt` (lines 45–48).
  `_quantities` in `InMemoryCartRepository` is private; only the read-only `Flow` is exposed.

### 2. Abstraction
* **Concept:** Hiding complex implementation details and showing only necessary interfaces to the user.
* **Code Reference 1:** `feature/driver/domain/TripRepository.kt` (lines 15–39).
  Defines `interface TripRepository` declaring `observeActiveTrips()`, `refresh()`, and `confirmStopDelivery()` without exposing whether data comes from SQLite, Retrofit, or in-memory fixtures.
* **Code Reference 2:** `core/network/TokenStore.kt` (lines 24–28).
  `interface TokenStore` abstracts storage so `AuthInterceptor` knows nothing about Android's `SharedPreferences`.

### 3. Inheritance
* **Concept:** Deriving a class from a parent class to inherit state and behavior.
* **Code Reference 1:** `MainActivity.kt` (line 22).
  `class MainActivity : ComponentActivity()` inherits Android lifecycle management and Compose integration (`setContent`).
* **Code Reference 2:** `core/database/DatabaseModule.kt` (line 21).
  `abstract class AppDatabase : RoomDatabase()` inherits Room transaction management, database opening, and connection pooling.
* **Code Reference 3:** `feature/customer/login/CustomerLoginViewModel.kt` (line 37).
  `class CustomerLoginViewModel : ViewModel()` inherits `viewModelScope` lifecycle cancellation.

### 4. Polymorphism
* **Concept:** The ability of different classes to respond to the same interface or base contract in specific ways.
* **Code Reference 1:** `feature/driver/di/DriverModule.kt` (lines 20–23).
  Hilt binds `NetworkTripRepository` to `TripRepository`. The entire UI operates polymorphically on `TripRepository`, allowing swapping between `NetworkTripRepository` and `MockTripRepository` with zero UI code changes.
* **Code Reference 2:** `core/common/DataResult.kt` (lines 46–49).
  The inline extension function `DataResult<T>.map` polymorphically evaluates whether the instance is `Success` or `Failure`.

### 5. Interfaces
* **Concept:** Contracts defining methods without storing instance state.
* **Code Reference 1:** `core/database/TripDao.kt` (lines 10–30).
  Room DAO contract defining database operations.
* **Code Reference 2:** `feature/auth/data/AuthApiService.kt` (lines 7–19).
  Retrofit HTTP contract declaring REST endpoints.

### 6. Sealed Interfaces / Classes
* **Concept:** Restricted class hierarchies providing compile-time exhaustive `when` expressions without `else` branches.
* **Code Reference 1:** `core/common/DataResult.kt` (lines 7–10, 16–44).
  `sealed interface DataResult<out T>` has exact subclasses `Success` and `Failure`. `sealed interface AppError` defines complete domain error possibilities (`NoConnection`, `Unauthorized`, `InvalidCredentials`, etc.).
* **Code Reference 2:** `core/common/UiState.kt` (lines 8–13).
  `sealed interface UiState<out T>` defines four states: `Loading`, `Success<T>`, `Empty`, `Error`.
* **Code Reference 3:** `feature/driver/login/DriverLoginViewModel.kt` (lines 38–40).
  `sealed interface DriverLoginEvent` defines one-off UI events.

### 7. Data Classes
* **Concept:** Classes designed specifically to hold data, auto-generating `equals()`, `hashCode()`, `toString()`, and `copy()`.
* **Code Reference 1:** `core/model/Trip.kt` (lines 8–20).
  `data class Trip(...)` contains immutable properties with computed properties (`completedStopCount`, `progress`).
* **Code Reference 2:** `feature/driver/deliveryconfirmation/DeliveryConfirmationViewModel.kt` (lines 21–38).
  `data class DeliveryConfirmationUiState(...)` enables immutable state emission where state updates use `uiState.value.copy(...)`.

### 8. Coroutines & Suspend Functions
* **Concept:** Light-weight threads for asynchronous, non-blocking operations.
* **Code Reference 1:** `feature/driver/trips/DriverTripsViewModel.kt` (lines 101–108).
  `viewModelScope.launch` dispatches asynchronous repository sync on the main dispatcher without blocking UI drawing.
* **Code Reference 2:** `feature/driver/domain/TripRepository.kt` (lines 26, 34).
  `suspend fun refresh(): DataResult<Unit>` can be paused and resumed without blocking thread execution.

### 9. StateFlow, SharedFlow & Channel
* **Concept:** Hot streams of state emissions and event messaging.
* **Code Reference 1:** `feature/driver/trips/DriverTripsViewModel.kt` (lines 63–85).
  `StateFlow<DriverTripsUiState>` created via `combine(...).stateIn(...)` with `SharingStarted.WhileSubscribed(5_000)`, keeping the pipeline alive for 5 seconds during configuration changes.
* **Code Reference 2:** `core/network/TokenStore.kt` (lines 57–68).
  `AuthEventBus` uses `MutableSharedFlow<AuthEvent>` with `BufferOverflow.DROP_OLDEST` to broadcast session logout events.
* **Code Reference 3:** `feature/customer/login/CustomerLoginViewModel.kt` (lines 44–45).
  `Channel<CustomerLoginEvent>` exposed via `receiveAsFlow()` guarantees one-off navigation events are consumed once.

### 10. Dependency Injection (Hilt)
* **Concept:** Providing dependencies to a class from the outside rather than instantiating them internally.
* **Code Reference 1:** `MyDistroApp.kt` (line 6) `@HiltAndroidApp` triggers Hilt code generation.
* **Code Reference 2:** `core/network/NetworkModule.kt` (lines 18–80).
  `@Module @InstallIn(SingletonComponent::class)` provides singleton instances of `OkHttpClient`, `Retrofit`, and API services.
* **Code Reference 3:** `feature/driver/deliveryconfirmation/DeliveryConfirmationViewModel.kt` (lines 40–44).
  `@HiltViewModel class DeliveryConfirmationViewModel @Inject constructor(...)` automatically receives `SavedStateHandle` and `TripRepository`.

---

## 6. CODEBASE WEAKNESSES & HONEST SENIOR RESPONSES

During a code review, seniors respect self-awareness over defensiveness. Here is the unvarnished assessment of weaknesses in this codebase and the exact answers to give.

### 1. Hardcoded Values & Mock IDs
* **The Critique:** "In `CustomerCartViewModel.kt` (lines 91–92), `organizationId = 'ff8f0186-1ca8-4657-82f3-ba659d94d93f'` and `deliveryAddress = 'User Default Address'` are hardcoded. Why are these magic strings in a ViewModel?"
* **Honest Response:**
  > *"You are completely right. That is a prototype shortcut. In production, `organizationId` must come from the authenticated user's session (`authRepository.session.value.organizationId`), and `deliveryAddress` must be selected from the customer's saved address book (`CustomerDeliveryAddressesRoute`). I isolated these in the ViewModel during integration testing with our ngrok dev backend so the end-to-end checkout flow could be demonstrated before the address-picker feature was finished."*

### 2. Plaintext Token Storage
* **The Critique:** "`PersistentTokenStore.kt` uses standard Android `SharedPreferences` (mode `Context.MODE_PRIVATE`) to save the JWT access token. On a rooted device, that token can be extracted in plaintext. Isn't that a security vulnerability?"
* **Honest Response:**
  > *"Yes, standard SharedPreferences is insecure for production JWTs. However, I deliberately abstracted token storage behind the `TokenStore` interface. Replacing `PersistentTokenStore` with `EncryptedSharedPreferences` (from AndroidX Security Crypto) or Keystore-backed storage requires modifying only the Hilt binding in `TokenStoreModule`, without touching `AuthInterceptor`, `NetworkAuthRepository`, or any ViewModel. I prioritized getting the architectural boundary right first."*

### 3. ngrok URL in BuildConfig and AndroidManifest
* **The Critique:** "In `app/build.gradle.kts`, `BASE_URL` points to an ephemeral ngrok URL (`https://gullible-given-sherry.ngrok-free.dev/`) across release and debug builds. Also, `AuthInterceptor` injects an `ngrok-skip-browser-warning` header."
* **Honest Response:**
  > *"The ngrok configuration was used for testing on physical devices against our local Spring Boot backend. In our next sprint, we are moving the base URLs into CI/CD build flavors (`dev`, `staging`, `prod`) using Gradle property injection. The ngrok bypass header in `AuthInterceptor` will be encapsulated behind a debug-only interceptor flavor."*

### 4. Testing Coverage Gaps
* **The Critique:** "You have unit tests for `ValidatorsTest` and `MockTripRepositoryTest`, but where are the ViewModel tests? Why are there no tests for `CustomerCartViewModel` or `DeliveryConfirmationViewModel`?"
* **Honest Response:**
  > *"That is currently the biggest gap in the repository. I focused first on testing the domain boundaries and business rules—specifically the OTP transition logic and Kenyan phone format normalizations. However, because our ViewModels use constructor injection with pure interfaces (`TripRepository`, `CartRepository`), they are trivial to test using `Turbine` for Flow testing and `StandardTestDispatcher`. Adding ViewModel unit tests is the top priority for our test sprint."*

### 5. Error Handling in `CustomerHomeViewModel`
* **The Critique:** "In `CustomerHomeViewModel.kt`, `catalogRepository.observeProducts` is called inside `flatMapLatest` without explicit `.catch` operators. What happens if the catalog stream throws?"
* **Honest Response:**
  > *"In the mock implementation, the stream is an in-memory `flowOf`, so it never throws. But against a real database or network source, an uncaught exception would terminate the Flow and crash the ViewModel. In `DriverTripsViewModel.kt` (line 135), I used `.catch { emit(UiState.Error(...)) }`. That same error handling must be ported to `CustomerHomeViewModel` before connecting it to `CustomerApiService`."*

### 6. Unused Imports & Cleanliness
* **The Critique:** "In `SplashViewModel.kt`, lines 8–9 import `kotlinx.coroutines.flow.first` and `kotlinx.coroutines.runBlocking`, and there is a comment talking about `runBlocking`, but line 22 just reads `authRepository.session.value` directly. Why is that dead code there?"
* **Honest Response:**
  > *"During initial prototyping, `session` was an asynchronous `Flow`, and I temporarily evaluated `runBlocking { session.first() }`. When we updated `AuthRepository` to expose a `StateFlow`, reading `.value` became synchronous and safe, but I failed to clean up the unused imports and comment. I will run a Detekt/ktlint pass to clean up stale imports across the project."*

---

## 7. 30 INTERVIEW QUESTIONS SENIORS WILL ASK (WITH MODEL ANSWERS)

### Architecture & Foundation

#### Q1: Why did you choose MVVM over MVI or MVC for this application?
**Model Answer:**  
*"We chose MVVM with Unidirectional Data Flow because it aligns natively with Jetpack Compose. In Compose, UI is a direct mathematical function of state: `UI = f(State)`. Our ViewModels (`DriverTripsViewModel.kt`, line 48) expose immutable `StateFlow<UiState>` objects that Compose observes via `collectAsStateWithLifecycle()`. MVI often introduces unnecessary boilerplate (intents, reducers) for simple forms, whereas classical MVC leads to massive Activities. Our architecture provides MVI-like unidirectional predictability while keeping ViewModel code concise and maintainable."*

#### Q2: What is the benefit of your 'Package by Feature' structure over 'Package by Layer'?
**Model Answer:**  
*"If we packaged by layer, we would have folders named `viewmodels/`, `screens/`, and `repositories/` containing dozens of unrelated files. When an engineer works on the Driver Delivery Confirmation feature, they would have to jump across four distant root directories. With Package by Feature (`feature/driver/deliveryconfirmation/`), all files related to that business domain—the Composable, ViewModel, and specific UI states—live together. It also creates clean module boundaries, making it easy to extract features into standalone Gradle modules later."*

#### Q3: Why do your repositories expose `Flow<T>` instead of `suspend fun getTrips(): List<Trip>`?
**Model Answer:**  
*"Exposing a `Flow` makes the repository a continuous Single Source of Truth (`TripRepository.kt`, line 18). If we only returned a one-off `List<Trip>`, any change—such as confirming a delivery on `DeliveryConfirmationScreen`—would require manual event buses or callbacks to notify `TripDetailsScreen` and `DriverTripsScreen` to reload. Because all screens observe the same `Flow`, when `NetworkTripRepository.confirmStopDelivery()` updates its internal state, every screen on the backstack updates automatically without explicit refresh signals."*

#### Q4: Why does `MyDistroNavGraph.kt` use a single NavHost instead of nesting separate NavHosts for driver and customer?
**Model Answer:**  
*"Nested `NavHost` instances in Jetpack Compose introduce complex backstack synchronization problems, transition clipping, and state duplication. In `MyDistroNavGraph.kt` (lines 60–65), we host all destinations within a single `NavHost`. We conditionally display the bottom navigation bar based on route membership (`DriverShellRoutes` and `CustomerShellRoutes`). This ensures detail screens—like `DeliveryConfirmationScreen`—remain truly full-screen and animated transitions between tabs and detail screens execute smoothly."*

#### Q5: What does `enableEdgeToEdge()` in `MainActivity.kt` do, and how is it managed?
**Model Answer:**  
*"`enableEdgeToEdge()` (line 25) configures the app window to draw behind the system status and navigation bars. Rather than applying global padding at the root `MainActivity`, individual screens handle insets. For instance, hero screens draw dark navy backgrounds behind the status bar, while content screens use `.statusBarsPadding()` or Compose `Scaffold` insets. In `DeliveryConfirmationScreen.kt` (line 139), we specifically apply `.imePadding()` so the form scrolls up cleanly when the soft keyboard opens."*

---

### Concurrency & Reactive Streams

#### Q6: Explain what `SharingStarted.WhileSubscribed(5_000)` does in your ViewModels.
**Model Answer:**  
*"In `DriverTripsViewModel.kt` (line 83), we convert a cold `combine` pipeline into a hot `StateFlow` using `stateIn`. `WhileSubscribed(5_000)` instructs the upstream Flow to stop collecting when there are zero active UI subscribers, but delays cancellation by 5,000 milliseconds (5 seconds). When an Android device rotates, the Activity is destroyed and recreated within a few hundred milliseconds. The 5-second buffer prevents the coroutine upstream from restarting, avoiding redundant network or database queries during screen rotation."*

#### Q7: Why do your Composables use `collectAsStateWithLifecycle()` instead of `collectAsState()`?
**Model Answer:**  
*"Standard `collectAsState()` continues collecting flow emissions as long as the Composable is in the composition hierarchy, even if the app is in the background or the screen is covered. `collectAsStateWithLifecycle()` (`CustomerCartRoute.kt`, line 63) is lifecycle-aware: it halts collection when the underlying `LifecycleOwner` drops below `Lifecycle.State.STARTED`. This conserves CPU cycles, battery life, and database query executions when the user leaves the app."*

#### Q8: Why did you use a `Channel` for `DriverLoginEvent` instead of a `MutableStateFlow`?
**Model Answer:**  
*"In `DriverLoginViewModel.kt` (lines 50–51), `LoginSucceeded` is a one-off event (an action to navigate), not a state. If we used `StateFlow`, the value would persist in memory. If the user navigated away and then returned, or rotated the screen, the ViewModel would re-emit `LoginSucceeded`, causing duplicate navigation events. A buffered `Channel` consumed via `receiveAsFlow()` guarantees that each event is processed exactly once."*

#### Q9: What is the difference between `MutableStateFlow` and `MutableSharedFlow` in your codebase?
**Model Answer:**  
*"`StateFlow` is a state holder: it always retains a current value, requires an initial value, and conflates updates (only emitting when the new value differs from the previous one). We use it for UI state (`uiState: StateFlow`). `SharedFlow` is an event broadcast channel: it does not require an initial value and does not conflate identical events. In `TokenStore.kt` (line 58), `AuthEventBus` uses `MutableSharedFlow<AuthEvent>` because an auth event (like `SessionExpired`) is an event signal, not persistent state."*

#### Q10: Why did you use `flatMapLatest` in `CustomerHomeViewModel.kt` (line 82)?
**Model Answer:**  
*"`CustomerHomeViewModel` combines selected category IDs and search queries into a `selection` flow. When the user rapidly changes categories or types search terms, `flatMapLatest` cancels the previous product lookup flow immediately and switches to the new one. This eliminates race conditions where an earlier, slower database query could emit after a newer query, displaying stale products."*

---

### Data, Database & Networking

#### Q11: How does `TripDao.replaceAll()` maintain database consistency?
**Model Answer:**  
*"In `TripDao.kt` (line 25), `replaceAll()` is annotated with `@Transaction`. It executes `clear()` followed by `upsertAll(trips)`. Without `@Transaction`, a database query occurring between the delete and insert operations would observe an empty table, causing the UI to briefly flash an empty state. Room executes both statements inside a single SQLite transaction, ensuring atomic updates."*

#### Q12: Why are `stops` and `itemsOnBoard` in `TripEntity` serialized as JSON strings instead of child tables?
**Model Answer:**  
*"In `TripEntity.kt` (lines 32–33), we store stops and items as JSON strings converted via `RoomConverters.kt`. `cached_trips` is strictly a read-through offline cache that is always refreshed and replaced wholesale from the backend API. We never query for individual stops across unrelated trips (e.g., `SELECT * FROM stops WHERE ...`). Creating relational child tables with foreign keys would add JOIN complexity and migration overhead with zero functional benefit."*

#### Q13: How does `AuthInterceptor` prevent infinite 401 logout loops?
**Model Answer:**  
*"In `AuthInterceptor.kt` (lines 42–45), when a response returns HTTP 401, the interceptor clears the stored token via `tokenStore.clear()` and publishes `AuthEvent.SessionExpired`. Additionally, line 51 implements `skipsAuth()`: if a request path contains `/auth/` (such as login or register calls), the interceptor never attaches an Authorization header. This prevents invalid login attempts from re-triggering session expired events."*

#### Q14: Why do you have both `DataResult<T>` and `UiState<T>`? Isn't that duplicate modeling?
**Model Answer:**  
*"No, they serve distinct layers with different lifecycles. `DataResult<T>` (`DataResult.kt`) is a two-state outcome model (`Success` vs `Failure`) used by repositories to return the result of an operation. `UiState<T>` (`UiState.kt`) is a four-state presentation model (`Loading`, `Success`, `Empty`, `Error`) used by ViewModels to tell Composables what to draw. A repository doesn't have an 'Empty' or 'Loading' state—it either returns data or fails. The ViewModel translates repository results into visual UI states."*

#### Q15: Why does `AppDatabase` use `fallbackToDestructiveMigration()`?
**Model Answer:**  
*"In `DatabaseModule.kt` (line 35), we set `fallbackToDestructiveMigration()`. Everything in `AppDatabase` is an offline cache of data that resides authoritatively on the Spring Boot backend. If we alter entity schemas during development, wiping and refetching the cache is safe. If the app ever stores unsynced local writes (like offline delivery confirmations pending sync), we would implement explicit Room `Migration` classes."*

---

### Dependency Injection (Hilt)

#### Q16: Why do you use `@Binds` instead of `@Provides` in `DriverModule.kt` and `AuthModule.kt`?
**Model Answer:**  
*"In `DriverModule.kt` (line 21), we use `@Binds fun bindTripRepository(impl: NetworkTripRepository): TripRepository`. `@Binds` is used for binding an implementation class to an interface. It is abstract, meaning Dagger generates no implementation class or factory code—it simply casts the constructor-injected class. `@Provides` requires generating a factory class and invoking methods at runtime. `@Binds` reduces generated code size and optimizes compile times."*

#### Q17: Why is `NetworkTripRepository` scoped with `@Singleton`?
**Model Answer:**  
*"In `DriverModule.kt` and `NetworkTripRepository.kt` (line 16), the repository is marked `@Singleton`. It maintains an in-memory `MutableStateFlow` of trips. If it were un-scoped (factory), `DriverTripsViewModel` and `DeliveryConfirmationViewModel` would each receive separate instances with separate in-memory flows. An update triggered by confirming a delivery on one screen would not propagate to the other."*

#### Q18: How does `DeliveryConfirmationViewModel` obtain its navigation arguments via Hilt?
**Model Answer:**  
*"In `DeliveryConfirmationViewModel.kt` (lines 41–47), Hilt injects `SavedStateHandle`. When using Navigation Compose, navigation route arguments (`Routes.Args.TRIP_ID` and `Routes.Args.STOP_ID`) are automatically bundled into the destination's `SavedStateHandle`. The ViewModel retrieves them via `checkNotNull(savedStateHandle[...])`, avoiding manual bundle extraction in Composables and surviving process death."*

#### Q19: Why are API services provided as separate interfaces in `NetworkModule.kt`?
**Model Answer:**  
*"In `NetworkModule.kt` (lines 63–79), we provide `ApiService`, `TripApiService`, `AuthApiService`, and `CustomerApiService` separately. Following the Interface Segregation Principle (ISP), features only depend on the endpoints they need. `DriverModule` has no dependency on `AuthApiService` or `CustomerApiService`, preventing coupling and simplifying mock injection during testing."*

---

### UI & Jetpack Compose

#### Q20: How does `OtpInput.kt` solve standard Android PIN entry usability issues?
**Model Answer:**  
*"Most mobile PIN implementations use six distinct `TextField` components, which routinely break focus order, fail on backspace across empty boxes, and fail on paste or SMS autofill. In `OtpInput.kt` (lines 33–60), we use a single hidden `BasicTextField` with transparent text overlaid on top of six decorative boxes. The user interacts with standard keyboard focus, clipboard paste, and autofill seamlessly, while the UI cleanly renders segmented characters."*

#### Q21: What is the purpose of `remember(cartUiState.items)` in `MyDistroNavGraph.kt`?
**Model Answer:**  
*"In `MyDistroNavGraph.kt` (lines 86–89), the customer navigation bar tabs are constructed using `remember(cartUiState.items)`. Reconstructing tab data objects on every recomposition would cause needless UI allocations. By keying `remember` to `cartUiState.items`, the tab items—and specifically the cart badge count—are only recalculated when items in the cart change."*

#### Q22: Why does `CustomerCartRoute.kt` use `ModalBottomSheet` instead of navigating to a new screen for M-Pesa payment?
**Model Answer:**  
*"Entering an M-Pesa payment phone number is a contextual sub-task of checkout, not an independent destination. Presenting it via a `ModalBottomSheet` (`CustomerCartRoute.kt`, line 83) keeps the customer visually grounded in their order context. It also allows immediate dismissal to review items without creating backstack clutter."*

#### Q23: How does `Trip.progress` safely avoid divide-by-zero crashes?
**Model Answer:**  
*"In `Trip.kt` (lines 26–28), `progress` is computed as:  
`get() = if (stops.isEmpty()) 0f else completedStopCount.toFloat() / stops.size`.  
If a newly scheduled trip has zero stops assigned, checking `stops.isEmpty()` prevents an `ArithmeticException` (NaN/divide-by-zero) and returns `0f`, ensuring progress bars render cleanly."*

#### Q24: What is the difference between `Dp` and `Sp` in your design system?
**Model Answer:**  
*"In `Dimens.kt`, `Dp` (Density-independent Pixels) represents layout dimensions like padding, margins, icon sizes, and corner radii, scaling with screen density. In `Type.kt`, `Sp` (Scale-independent Pixels) represents font sizes and line heights. `Sp` respects user accessibility font scaling preferences in Android system settings, ensuring text remains readable for visually impaired users."*

---

### Security, Performance & Scalability

#### Q25: Why is HTTP logging set to `Level.BASIC` in Debug and `Level.NONE` in Release?
**Model Answer:**  
*"In `NetworkModule.kt` (lines 28–32), we explicitly avoid `HttpLoggingInterceptor.Level.BODY`. BODY logging outputs complete HTTP headers and payloads to Logcat. That would expose Bearer JWT tokens, customer passwords, and M-Pesa phone numbers. In production (`Release`), logging is set to `NONE` to prevent sensitive data leakage and eliminate logging CPU overhead."*

#### Q26: Why does `TripCard` accept a `Trip` parameter rather than individual primitive properties?
**Model Answer:**  
*"Passing the domain model `Trip` (`TripCard.kt`) preserves semantic coherence. However, in Compose, passing unstable objects can cause unnecessary recomposition. Because `Trip` is an immutable `data class` with only primitive types and immutable `List` properties, the Compose compiler marks it stable. If stability issues arose, we would introduce an explicit `@Immutable` UI model."*

#### Q27: How does `DeliveryConfirmationViewModel` prevent double-tap submissions?
**Model Answer:**  
*"In `DeliveryConfirmationViewModel.kt` (lines 36–38 and 61–63), `canSubmit` requires `!isSubmitting && !isConfirmed`. As soon as the driver clicks confirm, `isSubmitting` is set to `true` synchronously before the coroutine launches network requests. The primary button binds `enabled = uiState.canSubmit`, immediately disabling touch events and preventing multiple delivery confirmation requests from hitting the server."*

#### Q28: How does `Validators.toE164Kenya()` normalize phone numbers?
**Model Answer:**  
*"In `Validators.kt` (lines 33–38), Kenyan numbers can be entered as `0712345678`, `+254712345678`, or `712345678`. The method strips spaces and hyphens, verifies validity against `KENYAN_PHONE` regex, removes leading `+`, `254`, and `0`, and prefixes the country code `254`. This guarantees that backend queries and M-Pesa STK push payloads receive standardized E.164 numbers regardless of user typing habits."*

#### Q29: What happens if a network call in `DriverTripsViewModel.refresh()` times out?
**Model Answer:**  
*"In `DriverTripsViewModel.kt` (lines 101–108), `tripRepository.refresh()` wraps network execution in `DataResult`. If a socket timeout occurs, `OkHttpClient` throws `SocketTimeoutException`, which the repository maps to `AppError.Timeout`. The ViewModel stores this in `refreshError`. The UI displays a non-intrusive warning banner over the existing cached list rather than wiping the screen, allowing the driver to continue viewing previously loaded delivery stops."*

#### Q30: If you were given two weeks to refactor this app for enterprise scale, what are the top three things you would do?
**Model Answer:**  
*"First, I would replace `PersistentTokenStore` with AndroidX `EncryptedSharedPreferences` to ensure JWT security on rooted devices. Second, I would implement unit test suites for all ViewModels using `Turbine` and `MockK`, bringing test coverage to enterprise standards. Third, I would extract multi-module Gradle boundaries (`:core:model`, `:core:network`, `:feature:driver`, `:feature:customer`) to decouple feature compilation, improve build times, and enforce strict API visibility."*

---

## 8. QUICK PRESENTATION CHEAT SHEET (TALKING POINTS)

When presenting to the Head of R&D or Senior Reviewers, remember these four pillars:

1. **Clean Separation of Concerns:**
   *"The UI doesn't know about databases or network protocols. ViewModels don't know about OkHttp or Compose Canvas. Repositories hide storage mechanisms behind clean domain interfaces."*
2. **Predictable State Flow (UDF):**
   *"State flows down through StateFlow; events flow up through explicit callbacks. Everything that renders on screen is a reaction to an immutable UiState snapshot."*
3. **Resilience & Offline First:**
   *"We cache active routes in Room. If network drops on a rural Kenyan highway, the driver still sees their active delivery manifest, stop coordinates, and customer contact names."*
4. **Testability by Design:**
   *"Every repository is an interface. Every ViewModel accepts dependencies through constructor injection. We can mock any backend behavior in milliseconds without running an emulator."*
