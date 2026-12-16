package am.sh.ameen_final_new_project.viewPkg;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import am.sh.ameen_final_new_project.R;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        // عرض الصفحة الرئيسية كصفحة افتراضية عند بدء التطبيق لأول مرة
        if (savedInstanceState == null) {
            replaceFragment(new HomeFragment());
        }
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_home) {
                // Load HomeFragment
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, new HomeFragment())
                        .commit();
                return true;

            } else if (id == R.id.nav_camera) {
                // Load CameraFragment
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, new CameraFragment())
                        .commit();
                return true;

            } else if (id == R.id.nav_settings) {
                // Find the Settings tab view on the navigation bar and attach the PopupMenu to it
                View settingsTabView = bottomNav.findViewById(R.id.nav_settings);
                showSettingsPopupMenu(settingsTabView != null ? settingsTabView : bottomNav);
                return false; // Return false so the currently open screen stays active behind the popup
            }

            return false;
        });
    }
    // دالة مساعدة لتبديل محتوى الـ FrameLayout //
    private void replaceFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    //when the project open it shows 3 dots (menu)
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu_dot, menu);
        return true;
    }
    //if i open the menu it should opens option for me to choose
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.itmHistory) {
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
            return true;
        }else if ((id == R.id.itmSignOut)) {
            showYesNoDialog();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
    }

    /**
     - بناء ديالوج
     */
    public void showYesNoDialog()
    {
        //تجهيز بنَاء شباك حوار "ديالوج" يتلقى بارمتر مؤشر للنشاط (اكتيفيتي) الحالي
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Sign out");// تحديد العنوان
        builder.setMessage("Are you sure?");// تحدي فحوى شباك الحوار
        //النص على الزر ومعالج الحدث
        builder.setPositiveButton("Yes", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                // معالجة حدث للموافقة
                //Toast is a function that gives us a message at the bottom of the screen
                Toast.makeText(MainActivity.this, "Signing out", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        //النص على الزر ومعالج الحدث
        builder.setNegativeButton("No", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                //معالجة حدث للموافقة
                //Toast is a function that gives us a message at the bottom of the screen
                Toast.makeText(MainActivity.this, "Not signing out", Toast.LENGTH_SHORT).show();
            }
        });
        AlertDialog dialog = builder.create();//بناء شباك الحوار -ديالوج
        dialog.show();//عرض الشباك
    }

    private void showSettingsPopupMenu(View anchor) {
        PopupMenu popupMenu = new PopupMenu(this, anchor);
        popupMenu.getMenuInflater().inflate(R.menu.main_menu_dot, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(menuItem -> {
            int itemId = menuItem.getItemId();

            if (itemId == R.id.itmHistory) {
                Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.itmSignOut) {
                // Handle sign out
                showYesNoDialog();

            } else if (itemId == R.id.itmNotification) {
                //Handle notification
                Intent intent = new Intent(MainActivity.this, Notification.class);
                startActivity(intent);
            }

            return false;
        });

        popupMenu.show();
    }
}