# Uploads a store APK to AppGallery Connect as a draft. Needs no gems.
#   ruby fastlane/upload_huawei.rb path/to/store.apk
# Takes HUAWEI_CLIENT_ID and HUAWEI_CLIENT_SECRET from the environment, and HUAWEI_APP_ID if set.
require_relative "lib/app_gallery"

begin
  apk = ARGV.fetch(0) { abort "Name the APK" }
  AppGallery
    .new(client_id: ENV["HUAWEI_CLIENT_ID"], client_secret: ENV["HUAWEI_CLIENT_SECRET"])
    .upload(apk, package: "com.kvrae.hisn", app_id: ENV["HUAWEI_APP_ID"])
rescue AppGallery::Error, SystemCallError, IOError, Timeout::Error, OpenSSL::SSL::SSLError => e
  abort "The upload failed. #{e.message}"
end
