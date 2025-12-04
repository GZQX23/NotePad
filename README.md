# NotePad-Android应用的介绍文档
## 一.期中实验的实现功能
是在原有的初始功能的基础上进行扩展，添加笔记时间戳和笔记查询的拓展基本功能，并且实现笔记分类和创建桌面便签的拓展附加功能

## 二.初始应用的功能

### 1.新建笔记和编辑笔记

(1)在主界面点击红色矩形所示按钮，新建笔记并进入编辑界面

<img src="resultPic/屏幕截图 2025-12-02 124310.png" alt="截图描述" width="300">

(2)进入笔记编辑界面后，可进行笔记编辑
<img src="resultPic/屏幕截图 2025-12-02 124512.png" alt="截图描述" width="300">

### 2.编辑标题

(1)在笔记编辑界面中点击菜单，显示的菜单条目中有“Edit title”

<img src="resultPic/屏幕截图 2025-12-02 124601.png" alt="截图描述" width="300">

(2)点击“Edit title”，可编辑笔记标题

<img src="resultPic/屏幕截图 2025-12-02 124621.png" alt="截图描述" width="300">

### 3.笔记列表

在进行笔记的新建和编辑后，在主界面中呈现笔记列表。在初始应用中笔记列表中的每个条目都只显示笔记标题

<img src="resultPic/屏幕截图 2025-12-02 124816.png" alt="截图描述" width="300">

## 三.拓展基本功能

### （一）.笔记条目增加时间戳显示

#### 1.功能要求

每个新建笔记都会保存新建时间并显示；在修改笔记后更新为修改时间

#### 2.实现思路和技术实现

(1)初始应用的noteslist_item.xml​ 笔记列表`item`只有一个标题，需要再添加一个`TextView`用来显示时间，布局使用 `LinearLayout`

```properties
<LinearLayout
    android:id="@+id/list_item_layout"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="10dp">

    <TextView
        android:id="@android:id/text1"
        android:layout_width="match_parent"
        android:layout_height="?android:attr/listPreferredItemHeight"
        android:textAppearance="?android:attr/textAppearanceLarge"
        android:gravity="center_vertical"
        android:paddingLeft="5dip"
        android:singleLine="true" />

    <!-- 新增时间戳显示 -->
    <TextView
        android:id="@+id/timestamp"
        android:layout_width="110dp"
        android:layout_height="match_parent"
        android:gravity="center_vertical"
        android:paddingLeft="5dip"
        android:textColor="@color/secondary_text"
        android:singleLine="true" />

</LinearLayout>
```
(2)NotePadProvider.java​ 中数据库表结构包含时间戳字段

```properties
db.execSQL("CREATE TABLE " + NotePad.Notes.TABLE_NAME + " ("
        + NotePad.Notes._ID + " INTEGER PRIMARY KEY,"
        + NotePad.Notes.COLUMN_NAME_TITLE + " TEXT,"
        + NotePad.Notes.COLUMN_NAME_NOTE + " TEXT,"
        + NotePad.Notes.COLUMN_NAME_CREATE_DATE + " INTEGER,"
        + NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE + " INTEGER"  // 时间戳字段
        + ");");
```



(3)在NotesList里在`PROJECTION`中加入修改时间作为显示在笔记列表的时间

```properties
private static final String[] PROJECTION = new String[] {
        NotePad.Notes._ID, // 0
        NotePad.Notes.COLUMN_NAME_TITLE, // 1
        NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,  // 新增时间戳字段
};
```

(4)在NotesList里，配置了数据列与视图的映射关系，添加了时间戳字段
```properties
String[] dataColumns = {
        NotePad.Notes.COLUMN_NAME_TITLE,
        NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE  // 时间戳字段
};

int[] viewIDs = {
        android.R.id.text1,
        R.id.timestamp  // 对应布局中的时间戳TextView
};
```

(5)在NotesList里，创建了 TimeFormatCursorAdapter类来自定义时间格式化适配器

```properties
private class TimeFormatCursorAdapter extends SimpleCursorAdapter {
    public TimeFormatCursorAdapter(Context context, int layout, Cursor c,
                                   String[] from, int[] to) {
        super(context, layout, c, from, to);
    }

    @Override
    public void setViewText(TextView v, String text) {
        // 如果是时间戳 TextView，进行格式化处理
        if (v.getId() == R.id.timestamp) {
            try {
                long timestamp = Long.parseLong(text);
                text = formatTimestamp(timestamp);
            } catch (NumberFormatException e) {
                text = "时间格式错误";
            }
        }
        super.setViewText(v, text);
    }
}
```
在NotesList里，实现了时间戳格式化功能
```properties
private String formatTimestamp(Long timestamp) {
    if (timestamp == null) return "";
    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
    return sdf.format(new Date(timestamp));
}
```


#### 3.实现效果界面截图

(1)创建笔记时显示创建时间
<img src="resultPic/屏幕截图 2025-12-02 124816.png" alt="截图描述" width="300">

(2)修改标题为“Aaa111”的笔记后显示的时间更新为最新修改的时间
<img src="resultPic/img.png" alt="截图描述" width="300">


### （二）.笔记查询功能

#### 1.功能要求

点击搜索按钮，进行搜索界面。初始状态的搜索界面不显示笔记条目。在输入搜索内容或回删一部分搜索内容后，系统根据输入内容和笔记的标题进行字符串匹配，刷新符合要求的笔记显示在笔记列表上，后续如果回删搜索内容至为空后，显示所有的笔记

#### 2.实现思路和技术实现

(1)在应用主界面添加一个搜索按钮。在`list_options_menu.xml`中添加了搜索输入框。

```properties
<EditText
    android:id="@+id/search_box"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:hint="搜索笔记..."
    android:imeOptions="actionSearch"
    android:inputType="text"/>
```

(2)在NotesList.java的onCreate()方法中设置搜索框的监听器.

```properties
EditText searchBox = (EditText) findViewById(R.id.search_box);
if (searchBox != null) {
    searchBox.setOnEditorActionListener(new TextView.OnEditorActionListener() {
        @Override
        public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || 
                (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                performSearch(v.getText().toString());
                return true;
            }
            return false;
        }
    });
}
```
(3)监听软键盘的"搜索"动作键，同时监听物理回车键，触发时调用performSearch()方法执行搜索

```properties
private void performSearch(String query) {
    if (TextUtils.isEmpty(query)) {
        // 搜索框为空时显示所有笔记
        refreshList(null);
    } else {
        // 构建搜索条件：标题或内容包含搜索词
        String selection = NotePad.Notes.COLUMN_NAME_TITLE + " LIKE ? OR " +
                          NotePad.Notes.COLUMN_NAME_NOTE + " LIKE ?";
        
        String[] selectionArgs = new String[] {
            "%" + query + "%",
            "%" + query + "%"
        };
        
        refreshList(selection, selectionArgs);
    }
}
```
(2)performSearch()方法执行搜索查询后执行refreshList()方法

```properties
  private void refreshList(String selection, String[] Args) {
        Cursor newCursor = getContentResolver().query( //  执行查询操作
                getIntent().getData(),// 目标URI（通常指向某个ContentProvid
                PROJECTION,// 要返回的列名数组
                selection,// WHERE条件语句
                Args,// 填充占位符的具体值
                NotePad.Notes.DEFAULT_SORT_ORDER// 排序方式
        );

        TimeFormatCursorAdapter adapter = (TimeFormatCursorAdapter) getListAdapter();//更新适配器数据
        adapter.changeCursor(newCursor);
        adapter.notifyDataSetChanged(); // 添加数据更新通知
    }
```

#### 3.实现效果界面截图

（1）点击搜索按钮，搜索内容为标题里含有的字符
<img src="resultPic/img_1.png" alt="截图描述" width="300">

（2）点击搜索按钮，搜索内容为空时显示所有笔记
<img src="resultPic/img_8.png" alt="截图描述" width="300">

## 四.拓展附加功能


### （一）.笔记分类功能

#### 1.功能要求
笔记分类功能允许用户为每个笔记指定一个分类标签，并在列表界面按分类筛选查看。系统提供了"默认分类"、"工作"、"个人"、"生活"、"旅游"五个预设分类。

#### 2.实现思路和技术实现

(1)在 NotePad.java中定义分类字段常量：
```properties
public static final class Notes implements BaseColumns {
    ...
    public static final String COLUMN_NAME_CATEGORY = "category";
    ...
}
```
(2)在 NotePadProvider.java的 DatabaseHelper类中，对数据库表进行了结构升级，新增分类字段
```properties
// 在onCreate方法中修改表结构，新增分类字段
@Override
public void onCreate(SQLiteDatabase db) {
    db.execSQL("CREATE TABLE " + NotePad.Notes.TABLE_NAME + " ("
            + NotePad.Notes._ID + " INTEGER PRIMARY KEY,"
            + NotePad.Notes.COLUMN_NAME_TITLE + " TEXT,"
            + NotePad.Notes.COLUMN_NAME_NOTE + " TEXT,"
            + NotePad.Notes.COLUMN_NAME_CREATE_DATE + " INTEGER,"
            + NotePad.Notes.COLUMN_NAME_CATEGORY + " TEXT DEFAULT '默认分类',"  // 新增分类字段
            + NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE + " INTEGER"
            + ");");
}
```
数据库版本升级处理
```properties
@Override
public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    if (oldVersion < 3) {
        // 添加分类字段的迁移逻辑
        db.execSQL("ALTER TABLE " + NotePad.Notes.TABLE_NAME +
                " ADD COLUMN " + NotePad.Notes.COLUMN_NAME_CATEGORY + " TEXT DEFAULT '默认分类'");
    }
}
```

(3)在 NotePadProvider.java中更新投影映射，包含分类字段
```properties
static {
    sNotesProjectionMap = new HashMap<String, String>();
    // ... 其他字段映射
    sNotesProjectionMap.put(NotePad.Notes.COLUMN_NAME_CATEGORY,
            NotePad.Notes.COLUMN_NAME_CATEGORY); // 添加分类映射
}

```

(4)note_editor.xml中添加分类选择下拉框

```properties
<Spinner
    android:id="@+id/category_spinner"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />
```

(5)在 NoteEditor.java中定义分类常量：
```properties
  private static final String[] NOTE_CATEGORIES = {
            "未分类", "工作", "个人", "生活", "旅游"
    };
```

(6)在 NoteEditor.java中在onCreate方法中初始化分类下拉框
```properties
protected void onCreate(Bundle savedInstanceState) {
    ...
    // 在onCreate方法中初始化分类下拉框
mCategorySpinner = (Spinner) findViewById(R.id.category_spinner);
mCategoryAdapter = new ArrayAdapter<String>(
        this,
        android.R.layout.simple_spinner_item,
        NOTE_CATEGORIES
);
mCategoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
mCategorySpinner.setAdapter(mCategoryAdapter);
...
}
```

(7)在 NoteEditor.java中加载分类数据
```properties
private void setCurrentCategory() {
    if (mCursor != null && mCursor.moveToFirst()) {
        int colCategoryIndex = mCursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_CATEGORY);
        if (colCategoryIndex != -1) {
            String currentCategory = mCursor.getString(colCategoryIndex);
            if (currentCategory == null || currentCategory.trim().isEmpty()) {
                currentCategory = "默认分类";
            }
            
            for (int i = 0; i < NOTE_CATEGORIES.length; i++) {
                if (NOTE_CATEGORIES[i].equals(currentCategory)) {
                    mCategorySpinner.setSelection(i);
                    break;
                }
            }
        }
    }
}
```

(8)在 updateNote方法中添加分类保存逻辑：
```properties
private final void updateNote(String text, String title) {
    ContentValues values = new ContentValues();
    // ... 其他字段处理
    
    // 添加分类信息到更新数据
    String selectedCategory = (String) mCategorySpinner.getSelectedItem();
    values.put(NotePad.Notes.COLUMN_NAME_CATEGORY, selectedCategory);
    
    // 执行更新操作
    getContentResolver().update(mUri, values, null, null);
}
```

(9)在 activity_notes_list.xml中添加分类过滤下拉框
```properties
<Spinner
    android:id="@+id/category_filter"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />
```

(10)分类过滤功能
```properties
private void initCategoryFilter() {
    mCategoryFilterSpinner = (Spinner) findViewById(R.id.category_filter);
    
    // 添加"所有分类"选项
    String[] allCategories = new String[NOTE_CATEGORIES.length + 1];
    allCategories[0] = "所有分类";
    System.arraycopy(NOTE_CATEGORIES, 0, allCategories, 1, NOTE_CATEGORIES.length);
    
    mCategoryFilterAdapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item, allCategories);
    mCategoryFilterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    mCategoryFilterSpinner.setAdapter(mCategoryFilterAdapter);
    
    // 设置分类过滤监听器
    mCategoryFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
            applyCategoryFilter(position);//分类过滤逻辑
        }
        
        @Override
        public void onNothingSelected(AdapterView<?> parent) {
        }
    });
}
```
分类过滤逻辑
```properties
private void applyCategoryFilter(int position) {
    if (position == 0) {
        // 显示所有分类
        refreshList(null);
    } else {
        // 显示指定分类
        String selectedCategory = NOTE_CATEGORIES[position - 1];
        String selection = NotePad.Notes.COLUMN_NAME_CATEGORY + " = ?";
        String[] selectionArgs = new String[] { selectedCategory };
        refreshList(selection, selectionArgs);
    }
}

```
(8)在NotesList中，添加分类常量定义，添加分类字段到投影映射
```properties
   private static final String[] NOTE_CATEGORIES = {
            "未分类", "工作", "个人", "生活", "旅游"
    };
 
```
  
```properties
private static final String[] PROJECTION = new String[] {
    NotePad.Notes._ID, // 0
    NotePad.Notes.COLUMN_NAME_TITLE, // 1
    NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, // 2
    NotePad.Notes.COLUMN_NAME_CATEGORY // 3 - 新增分类字段
};

```

#### 3.实现效果界面截图

（1）在笔记编辑界面点击选择分类为，旅游
<img src="resultPic/img_2.png" alt="截图描述" width="300">

（2）在主列表界面点击分类按钮，进行搜索对应的分类为旅游的所有笔记
<img src="resultPic/img_3.png" alt="截图描述" width="300">


### （二）.创建桌面便签功能

#### 1.功能要求
创建桌面便签功能允许用户将笔记以快捷方式的形式固定到手机桌面，点击桌面图标可直接打开对应的笔记进行编辑。

#### 2.实现思路和技术实现

(1)在笔记编辑界面（NoteEditor）的选项菜单中添加"创建桌面便签"菜单项
```properties
<!-- editor_options_menu.xml -->
<item
    android:id="@+id/menu_create_shortcut"
    android:title="创建桌面便签"
    android:showAsAction="never" />
```

(2)在NoteEdit类里，采用AlertDialog实现颜色选择器，提供5种便利贴风格颜色
```properties
// 颜色候选数组
private static final int[] COLOR_IDS = {
    0xFFFBF28E,  // 默认黄
    0xFF80CBC4,  // 薄荷绿
    0xFFFFAB91,  // 珊瑚橙
    0xFF90CAF9,  // 天空蓝
    0xFFF48FB1   // 樱花粉
};
```

(3)在NoteEdit类里，createTextIcon()根据笔记标题和选定颜色生成48dp的圆形图标

```properties
private Bitmap createTextIcon(String text, int bgColor) {
    int iconSize = (int) TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 48, getResources().getDisplayMetrics());

    Bitmap bmp = Bitmap.createBitmap(iconSize, iconSize, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(bmp);

    // 绘制圆角矩形背景
    Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    bg.setColor(bgColor);
    RectF r = new RectF(0, 0, iconSize, iconSize);
    c.drawRoundRect(r, iconSize * 0.12f, iconSize * 0.12f, bg);

    // 绘制文字（最多5个字符）
    TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    tp.setColor(Color.BLACK);
    tp.setTextAlign(Paint.Align.CENTER);
    tp.setTextSize(iconSize * 0.45f);
    String show = (text == null || text.isEmpty()) ? "便签" 
            : text.substring(0, Math.min(5, text.length()));
    Paint.FontMetrics fm = tp.getFontMetrics();
    float baseY = iconSize / 2f - (fm.ascent + fm.descent) / 2f;
    c.drawText(show, iconSize / 2f, baseY, tp);

    return bmp;
}
```

(4)在NoteEdit类里，针对Android 8.0（API 26）及以上版本使用ShortcutManager创建快捷方式

```properties
@TargetApi(Build.VERSION_CODES.O)
private void createShortcutForOreo() {
    try {
        String noteTitle = getCurrentNoteTitle();
        Bitmap iconBmp = createTextIcon(noteTitle, mUserColor);

        // 构建打开笔记的Intent
        Intent i = new Intent(this, NoteEditor.class);
        i.setAction(Intent.ACTION_EDIT);
        i.setData(mUri);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        // 创建ShortcutInfo对象
        ShortcutInfo sc = new ShortcutInfo.Builder(this, "note_" + mUri.getLastPathSegment())
                .setShortLabel(noteTitle)
                .setLongLabel(noteTitle)
                .setIcon(Icon.createWithBitmap(iconBmp))
                .setIntent(i)
                .build();

        // 请求固定快捷方式
        ShortcutManager sm = getSystemService(ShortcutManager.class);
        if (sm != null && sm.isRequestPinShortcutSupported()) {
            sm.requestPinShortcut(sc, null);
            Toast.makeText(this, "已申请桌面便签，请返回桌面查看", Toast.LENGTH_LONG).show();
        }
    } catch (Exception e) {
        Log.e(TAG, "快捷方式创建失败: " + e.getMessage());
        Toast.makeText(this, "创建失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }
}
```

#### 3.实现效果界面截图

（1）在笔记编辑界面的菜单部分点击创建桌面便签，选择便签颜色
<img src="resultPic/img_4.png" alt="截图描述" width="300">
<img src="resultPic/img_5.png" alt="截图描述" width="300">

（2）在主界面可以看见对应的桌面便签，桌面便签中间以标题的前5个字符，和选择的背景作为图标。
<img src="resultPic/img_6.png" alt="截图描述" width="300">

（3）点击对应的桌面便签，会跳转到对应的笔记编辑界面
<img src="resultPic/img_7.png" alt="截图描述" width="300">