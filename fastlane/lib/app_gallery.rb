require "digest"
require "json"
require "net/http"
require "uri"

# Huawei's Publishing API, with nothing but Ruby's own library, so that no other code sees the secret.
# Reference: https://developer.huawei.com/consumer/en/doc/AppGallery-connect-References/agcapi-publishingapi-0000001150409957
class AppGallery
  class Error < StandardError; end

  URL = "https://connect-api.cloud.huawei.com".freeze
  ICON = 0
  SCREENSHOTS = 2
  APP_PACKAGE = 5
  PORTRAIT = 0
  STILL_PARSING = [204_144_727, 204_144_660].freeze

  def initialize(client_id:, client_secret:, base: URL, log: method(:puts), wait: method(:sleep))
    raise Error, "HUAWEI_CLIENT_ID and HUAWEI_CLIENT_SECRET are needed" if [client_id, client_secret].any? { _1.to_s.empty? }

    @client_id = client_id
    @client_secret = client_secret
    @base = base
    @log = log
    @wait = wait
  end

  # Puts the APK, and the store page if given, into the draft of the next version. Nothing is published,
  # unless submit is true.
  def upload(apk, package:, app_id: nil, listing: nil, mainland_china: false, submit: false)
    log_in
    app_id = find_app(package) if app_id.to_s.empty?
    @mainland_china = mainland_china
    send_listing(app_id, listing) if listing
    @log.call("Uploading #{File.basename(apk)} (#{File.size(apk) / 1_000_000} MB)")
    attach(app_id, [apk], fileType: APP_PACKAGE)
    @log.call("The package is in the draft in AppGallery Connect")
    submit_for_review(app_id) if submit
  end

  private

  def log_in
    body = { grant_type: "client_credentials", client_id: @client_id, client_secret: @client_secret }
    answer = parse(request(:post, URI("#{@base}/api/oauth2/v1/token"), json: body), "token")
    @token = answer["access_token"] or raise Error, "Huawei refused the API client: #{reason(answer)}"
  end

  def find_app(package)
    apps = call(:get, "appid-list", { packageName: package })["appids"].to_a
    raise Error, "Huawei knows #{apps.size} apps named #{package}, not one. Create it, or set HUAWEI_APP_ID" unless apps.size == 1

    apps.first.fetch("value")
  end

  # Each language is added if the draft doesn't have it yet. Pictures take the place of those before them.
  def send_listing(app_id, listing)
    call(:put, "app-info", { appId: app_id }, { privacyPolicy: listing.privacy_policy })
    listing.pages.each do |page|
      call(:put, "app-language-info", { appId: app_id }, { lang: page.lang, **page.texts })
      attach(app_id, [page.icon], lang: page.lang, fileType: ICON)
      attach(app_id, page.screenshots, lang: page.lang, fileType: SCREENSHOTS, imgShowType: PORTRAIT)
      @log.call("#{page.lang}: the texts, the icon and #{page.screenshots.size} screenshots are in the draft")
    end
  end

  # Uploads the files, then tells Huawei what they are for.
  def attach(app_id, paths, **purpose)
    files = paths.map do |path|
      place = upload_place(app_id, path)
      send_file(place, path)
      { fileName: File.basename(path), fileDestUrl: place.fetch("objectId") }
    end
    call(:put, "app-file-info", { appId: app_id }, { **purpose, files: files })
  end

  def upload_place(app_id, path)
    call(:get, "upload-url/for-obs", {
           appId: app_id,
           fileName: File.basename(path),
           contentLength: File.size(path),
           sha256: Digest::SHA256.file(path).hexdigest,
           chineseMainlandFlag: @mainland_china ? 1 : 0
         }).fetch("urlInfo")
  end

  def send_file(place, path)
    uri = URI(place.fetch("url"))
    raise Error, "Huawei gave an upload address without encryption" unless uri.scheme == URI(@base).scheme

    File.open(path, "rb") { |file| request(:put, uri, headers: place["headers"].to_h, file: file) }
  end

  # Huawei reads a new package for a few minutes and refuses to submit it until then.
  def submit_for_review(app_id)
    5.times do
      @log.call("Waiting two minutes while Huawei reads the package")
      @wait.call(120)
      answer = call(:post, "app-submit", { appId: app_id }, accept: STILL_PARSING)
      return @log.call("Submitted for review") if code(answer).zero?

      @log.call("Not yet: #{reason(answer)}")
    end
    raise Error, "Huawei didn't accept the package for review. It stays in the draft"
  end

  def call(method, path, query, json = nil, accept: [])
    uri = URI("#{@base}/api/publish/v2/#{path}?#{URI.encode_www_form(query)}")
    headers = { "client_id" => @client_id, "Authorization" => "Bearer #{@token}" }
    answer = parse(request(method, uri, headers: headers, json: json), path)
    return answer if code(answer).zero? || accept.include?(code(answer))

    raise Error, "Huawei refused #{path}: #{reason(answer)}"
  end

  def request(method, uri, headers: {}, json: nil, file: nil)
    request = Net::HTTP.const_get(method.capitalize).new(uri, { "Content-Type" => "application/json" }.merge(headers))
    request.body = json.to_json if json
    if file
      request.body_stream = file
      request.content_length = file.size
    end
    options = { use_ssl: uri.scheme == "https", open_timeout: 30, read_timeout: 120, write_timeout: 120, max_retries: 0 }
    response = Net::HTTP.start(uri.host, uri.port, options) { |http| http.request(request) }
    # Only the path: the query of an upload address can hold a signature.
    raise Error, "#{uri.host}#{uri.path} answered #{response.code}" unless response.is_a?(Net::HTTPSuccess)

    response.body
  end

  def parse(body, what)
    JSON.parse(body)
  rescue JSON::ParserError
    raise Error, "Huawei's answer to #{what} isn't JSON"
  end

  # Documented as text with JSON inside, but sent as an object.
  def ret(answer)
    value = answer["ret"]
    value = JSON.parse(value) if value.is_a?(String)
    value.is_a?(Hash) ? value : {}
  rescue JSON::ParserError
    {}
  end

  def code(answer) = Integer(ret(answer)["code"] || -1)

  def reason(answer) = "#{ret(answer)['msg'] || 'no reason given'} (#{ret(answer)['code'] || 'no code'})"
end
