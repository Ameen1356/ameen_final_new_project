# Plant Care Assistant App - Code Documentation

This document provides a comprehensive overview of the architecture, repositories, services, activities, and utilities in the **Plant Care Assistant** application (`ameen_final_new_project`).

---

## 1. Network & Repositories (`repositories/`, `model/code_for_project/`)

### [PlantRepository.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/repositories/PlantRepository.java)
- **Purpose**: Acts as the data bridge between the app and the **Plant.id API** using Retrofit.
- **Key Functions**:
  - `identifyPlantImage(...)`: Encodes captured plant image files to Base64, submits them for identification and health checking, and returns care guides, watering requirements, toxicity info, and taxonomy.
  - `searchPlantByName(...)`: Searches for plants by keyword in either English or Arabic.
  - `fetchDetailsForToken(...)`: Fetches full encyclopedia details, care instructions, and taxonomy using access tokens.

### [PlantApiService.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/model/code_for_project/PlantApiService.java)
- **Purpose**: Retrofit REST interface defining HTTP endpoints for plant identification, search, and health diagnosis.

### [SearchHistoryManager.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/model/code_for_project/SearchHistoryManager.java)
- **Purpose**: Persists recent plant search queries using `SharedPreferences`.
- **Key Functions**: Maintains a capped list of up to the last 10 searched plant terms, allowing users to view and clear their search history.

### [PlantReminderScheduler.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/model/code_for_project/PlantReminderScheduler.java) & [WateringReminderReceiver.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/model/code_for_project/WateringReminderReceiver.java)
- **Purpose**: Manages scheduling and triggering of local push notifications for plant watering reminders using Android's `AlarmManager` and `BroadcastReceiver`.

### [LanguageHelper.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/model/code_for_project/LanguageHelper.java)
- **Purpose**: Manages application-wide localization and language switching (supporting Arabic and English).

---

## 2. Activities & Fragments (`viewPkg/`)

### [MainActivity.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/viewPkg/MainActivity.java)
- **Purpose**: The main container activity holding bottom navigation and coordinating fragment switching (Home, Camera, Settings, etc.). Also requests runtime `POST_NOTIFICATIONS` permissions on Android 13+.

### [HomeFragment.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/viewPkg/HomeFragment.java)
- **Purpose**: Search and explore interface. Users can search for plants by name, view detailed care guides, toxicity warnings, and automatically save search queries to `SearchHistoryManager`.

### [CameraFragment.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/viewPkg/CameraFragment.java)
- **Purpose**: Captures photos of plants using the device camera and passes them to `PlantRepository` for AI identification and health analysis.

### [Notification.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/viewPkg/Notification.java)
- **Purpose**: Watering reminder settings screen. Allows users to configure reminder intervals, preferred times, quiet hours, and notification language preferences saved via `SharedPreferences`.

### [HistoryActivity.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/viewPkg/HistoryActivity.java)
- **Purpose**: Displays a modern, card-based list of the user's last 10 plant search queries with options to clear history.

### [SigninActivity.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/viewPkg/SigninActivity.java) & [SignUpActivity.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/viewPkg/SignUpActivity.java)
- **Purpose**: User account authentication and registration workflows.

---

## 3. ViewModels & Database (`viewkmodel/`, `model/`)

### [PlantViewModel.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/viewkmodel/PlantViewModel.java)
- **Purpose**: MVVM ViewModel managing plant search states and UI data reactive flows using LiveData / Coroutines.

### [AppDataBase.java](file:///C:/Users/class01/AndroidStudioProjects/ameen_final_new_project/app/src/main/java/am/sh/ameen_final_new_project/model/AppDataBase.java)
- **Purpose**: Local database configuration for storing user tasks, user profiles, and app data.
