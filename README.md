## 📍DIGICACHE
DigiCache is an interactive, campus-wide digital geocaching experience designed to promote interaction among USC students!
By scanning QR codes posted around campus, Trojans can respond to various prompts with either a song, text, or image,
all while viewing what others have uploaded, too.

This is a student-led project! Here's a little behind-the-scenes:


https://github.com/user-attachments/assets/061f3da3-63d1-4b87-b41f-16a87386eba7


## Image storage

Uploaded images are stored either on local disk or in Amazon S3. The database (SQLite) only keeps each image's
metadata and a storage key such as `images/<id>.png`; the bytes live in the storage backend.

| Variable | Purpose |
| --- | --- |
| `STORAGE_BACKEND` | `s3` to use Amazon S3; unset or `local` keeps files on disk |
| `S3_BUCKET` | Bucket name (required for S3) |
| `AWS_REGION` | Bucket region, e.g. `us-east-2` (required for S3) |
| `S3_PREFIX` | Optional folder inside the bucket, e.g. `digicache` |
| `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` | Credentials, read by the AWS SDK. Never commit these. |
| `IMAGE_STORAGE_DIR` | Folder for the local backend (default `data/images`) |

### Setting up S3

1. In the AWS console, create a private S3 bucket (leave "Block all public access" on).
2. Create an IAM user for the app with only this policy (replace the bucket name):

   ```json
   {
     "Version": "2012-10-17",
     "Statement": [{
       "Effect": "Allow",
       "Action": ["s3:PutObject", "s3:GetObject", "s3:DeleteObject"],
       "Resource": "arn:aws:s3:::YOUR-BUCKET/*"
     }]
   }
   ```
3. Create an access key for that user and add the variables above to the Railway service.
4. Redeploy. The startup log prints which storage backend is active.

Images already on the Railway volume are not copied to S3 automatically.

### Running tests

```
mvn test
```

`S3ImageStorageTest` uses a mocked S3 client, so no AWS account is needed to run the tests.
