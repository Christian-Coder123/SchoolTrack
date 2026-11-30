<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent" android:layout_height="match_parent"
    android:orientation="vertical" android:gravity="center"
    android:background="#222222" android:padding="24dp">

  <ImageView android:layout_width="200dp" android:layout_height="100dp"
      android:src="@drawable/logo" />
  <TextView android:layout_width="wrap_content" android:layout_height="wrap_content"
      android:text="Welcome to Products Ordering App"
      android:textColor="#FFFFFF" android:textSize="22sp"
      android:textStyle="bold" android:gravity="center" />
  <Button android:id="@+id/btnLogin" android:layout_width="match_parent"
      android:layout_height="wrap_content" android:text="Login" />
</LinearLayout>