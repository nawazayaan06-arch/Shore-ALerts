SHORE SMP DONATION ALERTS (Fabric 1.21.11, client side)

BUILD THE .JAR (free, no software needed, use a computer browser)
1. Make a GitHub account, create a new repository.
2. Unzip this. Upload everything inside the shorealerts folder to the repository.
   The .github folder is hidden on some computers. If it did not upload:
   Add file > Create new file, name it .github/workflows/build.yml and paste that file's text in.
3. Open the Actions tab, open "build", wait for the green tick.
   (Red X? Copy the error text and send it to Claude.)
4. Download "shorealerts-jar", unzip it, put the .jar in your .minecraft/mods folder
   together with Fabric API for 1.21.11.

TEST
/shore test YourName 10m
/shore test YourName 100m
/shore test YourName 1b
/shore test YourName 10b

IF A REAL PAYMENT SHOWS NOTHING
Right after the payment, type /shore last and send that line to Claude.
The message format is set in .minecraft/config/shorealerts.txt (/shore reload after editing).
Under 10M shows no alert.
