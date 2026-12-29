# For the release workflow. Needs no gems.
#   ruby fastlane/release_info.rb version          name=1.0.0 and code=1
#   ruby fastlane/release_info.rb check v1.0.0     fails unless the tag, the changelog and the store notes fit the version
#   ruby fastlane/release_info.rb notes            the changelog entry of this version
require_relative "lib/changelog"
require_relative "lib/store_notes"
require_relative "lib/version_file"

root = File.expand_path("..", __dir__)

begin
  version = VersionFile.new(File.join(root, "version.properties"))
  changelog = Changelog.new(File.join(root, "fastlane", "CHANGELOG.md"))
  case ARGV[0]
  when "version"
    puts "name=#{version.name}", "code=#{version.code}"
  when "check"
    raise "The tag is #{ARGV[1].inspect}, but version.properties says #{version.tag}" unless ARGV[1] == version.tag

    changelog.notes(version.name)
    StoreNotes.check(root, version.code)
  when "notes"
    puts changelog.notes(version.name)
  else
    raise "Use version, check TAG or notes"
  end
rescue StandardError => e
  abort e.message
end
