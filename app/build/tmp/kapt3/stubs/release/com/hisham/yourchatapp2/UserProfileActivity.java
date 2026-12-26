package com.hisham.yourchatapp2;

@kotlin.Metadata(mv = {1, 9, 0}, k = 1, xi = 48, d1 = {"\u0000J\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010 \n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0010\u0002\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0002\b\b\u0018\u00002\u00020\u0001B\u0005\u00a2\u0006\u0002\u0010\u0002J\b\u0010\u0018\u001a\u00020\u0019H\u0002J\b\u0010\u001a\u001a\u00020\bH\u0002J\b\u0010\u001b\u001a\u00020\u0019H\u0002J\b\u0010\u001c\u001a\u00020\u0019H\u0002J\u0012\u0010\u001d\u001a\u00020\u00192\b\u0010\u001e\u001a\u0004\u0018\u00010\u001fH\u0014J\b\u0010 \u001a\u00020\u0019H\u0002J\b\u0010!\u001a\u00020\u0019H\u0002J\b\u0010\"\u001a\u00020\u0019H\u0002J\u0010\u0010#\u001a\u00020\u00192\u0006\u0010$\u001a\u00020\bH\u0002J\u0010\u0010%\u001a\u00020\u00192\u0006\u0010&\u001a\u00020\bH\u0002R\u000e\u0010\u0003\u001a\u00020\u0004X\u0082.\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0005\u001a\u00020\u0006X\u0082.\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\bX\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\nX\u0082.\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\fX\u0082.\u00a2\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\fX\u0082.\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000e\u001a\u00020\bX\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u0014\u0010\u000f\u001a\b\u0012\u0004\u0012\u00020\b0\u0010X\u0082\u0004\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0011\u001a\u00020\u0012X\u0082.\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0013\u001a\u00020\u0012X\u0082.\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0014\u001a\u00020\u0012X\u0082.\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0015\u001a\u00020\u0012X\u0082.\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0016\u001a\u00020\bX\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0017\u001a\u00020\bX\u0082\u000e\u00a2\u0006\u0002\n\u0000\u00a8\u0006\'"}, d2 = {"Lcom/hisham/yourchatapp2/UserProfileActivity;", "Lcom/hisham/yourchatapp2/BaseActivity;", "()V", "auth", "Lcom/google/firebase/auth/FirebaseAuth;", "btnPickQuote", "Landroid/widget/Button;", "currentUserId", "", "database", "Lcom/google/firebase/database/FirebaseDatabase;", "ivCopyProfile", "Landroid/widget/ImageView;", "ivSendMessage", "otherUserUid", "quotes", "", "tvBio", "Landroid/widget/TextView;", "tvEmail", "tvName", "tvQuote", "userEmail", "userName", "copyProfileToClipboard", "", "effectiveUid", "initViews", "loadUserData", "onCreate", "savedInstanceState", "Landroid/os/Bundle;", "setupClickListeners", "showBioEditDialog", "showQuotePicker", "updateUserBio", "newBio", "updateUserQuote", "quote", "app_release"})
@kotlin.Suppress(names = {"DEPRECATION"})
public final class UserProfileActivity extends com.hisham.yourchatapp2.BaseActivity {
    private android.widget.TextView tvName;
    private android.widget.TextView tvEmail;
    private android.widget.TextView tvBio;
    private android.widget.TextView tvQuote;
    private android.widget.ImageView ivSendMessage;
    private android.widget.ImageView ivCopyProfile;
    private android.widget.Button btnPickQuote;
    private com.google.firebase.auth.FirebaseAuth auth;
    private com.google.firebase.database.FirebaseDatabase database;
    @org.jetbrains.annotations.NotNull()
    private java.lang.String currentUserId = "";
    @org.jetbrains.annotations.NotNull()
    private java.lang.String otherUserUid = "";
    @org.jetbrains.annotations.NotNull()
    private java.lang.String userName = "";
    @org.jetbrains.annotations.NotNull()
    private java.lang.String userEmail = "";
    @org.jetbrains.annotations.NotNull()
    private final java.util.List<java.lang.String> quotes = null;
    
    public UserProfileActivity() {
        super();
    }
    
    private final java.lang.String effectiveUid() {
        return null;
    }
    
    @java.lang.Override()
    protected void onCreate(@org.jetbrains.annotations.Nullable()
    android.os.Bundle savedInstanceState) {
    }
    
    private final void initViews() {
    }
    
    private final void loadUserData() {
    }
    
    private final void setupClickListeners() {
    }
    
    private final void showBioEditDialog() {
    }
    
    private final void updateUserBio(java.lang.String newBio) {
    }
    
    private final void showQuotePicker() {
    }
    
    private final void updateUserQuote(java.lang.String quote) {
    }
    
    private final void copyProfileToClipboard() {
    }
}