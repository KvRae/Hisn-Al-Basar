# Uploads a store APK and the store page to AppGallery Connect as a draft. Needs no gems.
#   ruby fastlane/upload_huawei.rb path/to/store.apk
# Takes HUAWEI_CLIENT_ID and HUAWEI_CLIENT_SECRET from the environment, and HUAWEI_APP_ID if set.
require_relative "lib/app_gallery"
require_relative "lib/store_listing"
require_relative "lib/version_file"

begin
  apk = ARGV.fetch(0) { abort "Name the APK" }
  root = File.expand_path("..", __dir__)
  listing = StoreListing.new(root, VersionFile.new(File.join(root, "version.properties")).code)
  AppGallery
    .new(client_id: ENV["HUAWEI_CLIENT_ID"], client_secret: ENV["HUAWEI_CLIENT_SECRET"])
    .upload(apk, package: "com.kvrae.hisn", app_id: ENV["HUAWEI_APP_ID"], listing: listing)
rescue SystemCallError, IOError, Timeout::Error, OpenSSL::SSL::SSLError, RuntimeError, AppGallery::Error => e
  abort "The upload failed. #{e.message}"
end
