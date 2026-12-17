/*
 * Copyright (C) 2026 Morphe
 * Copyright © 2026 hxreborn
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * Ported from MorpheApp/morphe-patches:
 * https://github.com/MorpheApp/morphe-patches/commit/99d0f41e5ca1a043d8b512556b077acf35ba5db6
 * Commit 99d0f41e5ca1a043d8b512556b077acf35ba5db6 (2026-07-25),
 * extensions/reddit/src/main/java/app/morphe/extension/reddit/patches/SpoofSignaturePatch.java
 *
 * Adapted from:
 * https://github.com/L-JINBIN/ApkSignatureKillerEx/blob/3e6a8dc7de1b108dc70647f62bc499d7b68852b2/killer/src/main/java/bin/mt/signature/KillerApplication.java
 */
package app.hxreborn.extension.shared.signature;

import java.lang.reflect.Field;
import java.util.Map;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.RemoteException;
import android.util.Base64;

@SuppressWarnings("unused")
public class SpoofSignature extends Application {

    private static PackageManagerBinder packageManagerBinder;

    private static Object spoofedPackageManager;

    private static Signature spoofedSignature;

    // BOS fail-open: placeholders only in <clinit> (the patcher rewrites these
    // two strings there). No reflection, decoding or throwing in the static
    // initializer: a failure there is ExceptionInInitializerError and kills
    // the app before any try/catch can run. Real setup is lazy, below.
    private static String packageName;

    private static String certificate;

    private static volatile boolean disabled;

    private static volatile boolean initialized;

    static {
        packageName = "<package-name>";
        certificate = "<certificate>";
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        // BOS fail-open: any spoofing failure disables spoofing for this
        // process and the app runs stock instead of closing at launch.
        try {
            initialize(base);
        } catch (Throwable ignored) {
            disabled = true;
        }
    }

    private static void initialize(Context base) {
        if (disabled || initialized) {
            return;
        }
        initialized = true;
        spoofedSignature = new Signature(Base64.decode(certificate, Base64.DEFAULT));
        try {
            spoofPackageInfoCreator(packageName);
        } catch (Throwable ignored) {
            try {
                spoofPackageManagerBinder(packageName);
            } catch (Throwable ignoredAgain) {
                disabled = true;
                return;
            }
        }
        PackageManager packageManager = base.getPackageManager();
        if (packageManagerBinder != null) {
            replacePackageManagerProxy(packageManager);
            packageManagerBinder.learnPackageInfoTransactionCode(packageManager);
        }
        spoofCachedPackageInfo(packageManager, base.getPackageName());
    }

    private static void spoofPackageInfoCreator(String packageName) throws ReflectiveOperationException {
        Parcelable.Creator<PackageInfo> original = PackageInfo.CREATOR;

        Parcelable.Creator<PackageInfo> creator = new Parcelable.Creator<>() {
            @Override
            public PackageInfo createFromParcel(Parcel source) {
                PackageInfo packageInfo = original.createFromParcel(source);
                try {
                    if (!disabled) {
                        spoofSignatures(packageInfo, packageName, spoofedSignature);
                    }
                } catch (Throwable ignored) {
                    disabled = true;
                }

                return packageInfo;
            }

            @Override
            public PackageInfo[] newArray(int size) {
                return original.newArray(size);
            }
        };

        Field creatorField = PackageInfo.class.getDeclaredField("CREATOR");
        creatorField.setAccessible(true);
        creatorField.set(null, creator);
    }

    @SuppressWarnings("deprecation")
    private static void spoofCachedPackageInfo(PackageManager packageManager, String packageName) {
        spoofCachedPackageInfo(packageManager, packageName, PackageManager.GET_SIGNATURES);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            spoofCachedPackageInfo(packageManager, packageName, PackageManager.GET_SIGNING_CERTIFICATES);
            spoofCachedPackageInfo(packageManager, packageName,
                    PackageManager.GET_SIGNATURES | PackageManager.GET_SIGNING_CERTIFICATES);
        }
    }

    private static void spoofCachedPackageInfo(PackageManager packageManager, String packageName, int flags) {
        try {
            spoofSignatures(packageManager.getPackageInfo(packageName, flags), packageName, spoofedSignature);
        } catch (Throwable ignored) {
            disabled = true;
        }
    }

    @SuppressWarnings({ "unchecked", "DataFlowIssue" })
    @SuppressLint({ "DiscouragedPrivateApi", "PrivateApi" })
    private static void spoofPackageManagerBinder(String packageName) {
        try {
            Class<?> activityThread = Class.forName("android.app.ActivityThread");
            IInterface original = (IInterface) activityThread.getDeclaredMethod("getPackageManager").invoke(null);
            PackageManagerBinder binder = new PackageManagerBinder(original.asBinder(), packageName, spoofedSignature);
            Object packageManager = Class.forName("android.content.pm.IPackageManager$Stub")
                .getDeclaredMethod("asInterface", IBinder.class)
                .invoke(null, binder);

            Field packageManagerField = activityThread.getDeclaredField("sPackageManager");
            packageManagerField.setAccessible(true);
            packageManagerField.set(null, packageManager);

            Field cacheField = Class.forName("android.os.ServiceManager").getDeclaredField("sCache");
            cacheField.setAccessible(true);
            ((Map<String, IBinder>) cacheField.get(null)).put("package", binder);

            packageManagerBinder = binder;
            spoofedPackageManager = packageManager;
        } catch (Throwable ignored) {
            disabled = true;
        }
    }

    @SuppressLint({ "DiscouragedPrivateApi", "PrivateApi" })
    private static void replacePackageManagerProxy(PackageManager packageManager) {
        try {
            Field binderField = packageManager.getClass().getDeclaredField("mPM");
            binderField.setAccessible(true);
            binderField.set(packageManager, spoofedPackageManager);
        } catch (Throwable ignored) {
            disabled = true;
        }
    }

    @SuppressWarnings("deprecation")
    private static void spoofSignatures(PackageInfo packageInfo, String packageName, Signature spoofed) {
        if (packageInfo == null || spoofed == null || packageName == null
                || !packageName.equals(packageInfo.packageName)) {
            return;
        }

        replaceFirst(packageInfo.signatures, spoofed);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && packageInfo.signingInfo != null) {
            replaceFirst(packageInfo.signingInfo.getApkContentsSigners(), spoofed);
        }
    }

    private static void replaceFirst(Signature[] signatures, Signature spoofed) {
        if (signatures != null && signatures.length > 0) {
            signatures[0] = spoofed;
        }
    }

    private static final class PackageManagerBinder extends Binder {

        private final IBinder original;

        private final String packageName;

        private final Signature spoofed;

        private volatile Thread learningThread;

        private volatile int packageInfoTransactionCode = -1;

        PackageManagerBinder(IBinder original, String packageName, Signature spoofed) {
            this.original = original;
            this.packageName = packageName;
            this.spoofed = spoofed;
        }

        void learnPackageInfoTransactionCode(PackageManager packageManager) {
            this.learningThread = Thread.currentThread();
            try {
                packageManager.getPackageInfo(this.packageName,
                        PackageManager.GET_CONFIGURATIONS | PackageManager.GET_GIDS);
            } catch (Throwable ignored) {
                disabled = true;
            } finally {
                this.learningThread = null;
            }

            if (this.packageInfoTransactionCode < 0) {
                disabled = true;
            }
        }

        @Override
        @SuppressWarnings("NullableProblems")
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (this.packageInfoTransactionCode < 0 && Thread.currentThread() == this.learningThread) {
                this.packageInfoTransactionCode = code;
            }

            boolean handled = this.original.transact(code, data, reply, flags);
            if (!disabled && handled && reply != null && code == this.packageInfoTransactionCode) {
                try {
                    spoofReply(reply);
                } catch (Throwable ignored) {
                    disabled = true;
                }
            }

            return handled;
        }

        private void spoofReply(Parcel reply) {
            reply.setDataPosition(0);
            try {
                reply.readException();
            } catch (RuntimeException ex) {
                return;
            }

            int resultStart = reply.dataPosition();
            PackageInfo packageInfo = reply.readTypedObject(PackageInfo.CREATOR);
            if (packageInfo == null || !this.packageName.equals(packageInfo.packageName)) {
                return;
            }

            spoofSignatures(packageInfo, this.packageName, this.spoofed);
            reply.setDataSize(resultStart);
            reply.setDataPosition(resultStart);
            reply.writeTypedObject(packageInfo, Parcelable.PARCELABLE_WRITE_RETURN_VALUE);
        }

    }

}
